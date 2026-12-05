package br.com.maodeobra.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Regras de acesso da API (spec 001) com tokens JWT reais.
 * Os controllers ficam de fora: uma requisição autorizada chega ao Spring MVC e recebe 404;
 * uma barrada pela segurança recebe 401 (sem login válido) ou 403 (sem permissão).
 */
@WebMvcTest(excludeFilters = @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = RestController.class))
@Import({SegurancaConfig.class, JwtConfig.class})
@TestPropertySource(properties = {
        "app.seguranca.jwt.segredo=" + SegurancaConfigTest.SEGREDO,
        "app.seguranca.jwt.emissor=mao-de-obra"
})
class SegurancaConfigTest {

    static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Sem token, rotas da API exigem login (401)")
    void semTokenRecebe401() throws Exception {
        mvc.perform(get("/api/cotacoes")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Rotas públicas de autenticação não exigem token")
    void rotasDeAutenticacaoSaoPublicas() throws Exception {
        mvc.perform(post("/api/auth/login")).andExpect(status().isNotFound());
        mvc.perform(post("/api/auth/cadastro")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Documentação da API é pública; o restante fora de /api continua bloqueado")
    void documentacaoPublica() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
        mvc.perform(post("/v3/api-docs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/qualquer-outra-coisa")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("CLIENTE autenticado acessa a API")
    void clienteAcessaApi() throws Exception {
        mvc.perform(get("/api/cotacoes").header("Authorization", bearer(token("CLIENTE"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("CA-001-06: CLIENTE não acessa rotas de administração (403)")
    void clienteNaoAcessaAdmin() throws Exception {
        mvc.perform(get("/api/admin/empresas").header("Authorization", bearer(token("CLIENTE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ADMIN acessa rotas de administração")
    void adminAcessaAdmin() throws Exception {
        mvc.perform(get("/api/admin/empresas").header("Authorization", bearer(token("ADMIN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Token assinado com outra chave é rejeitado (401)")
    void tokenComOutraChave() throws Exception {
        JwtEncoder outroEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "outra-chave-qualquer-com-mais-de-32-bytes".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        String token = gerar(outroEncoder, "CLIENTE", "mao-de-obra", Instant.now().plus(15, ChronoUnit.MINUTES));

        mvc.perform(get("/api/cotacoes").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token de outro emissor é rejeitado (401)")
    void tokenDeOutroEmissor() throws Exception {
        String token = gerar(jwtEncoder, "CLIENTE", "outro-sistema", Instant.now().plus(15, ChronoUnit.MINUTES));

        mvc.perform(get("/api/cotacoes").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token expirado é rejeitado (401)")
    void tokenExpirado() throws Exception {
        String token = gerar(jwtEncoder, "CLIENTE", "mao-de-obra", Instant.now().minus(30, ChronoUnit.MINUTES));

        mvc.perform(get("/api/cotacoes").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("RN-001-03: senhas são gravadas com BCrypt")
    void senhaComBcrypt() {
        String hash = passwordEncoder.encode("Senha123");

        assertThat(hash).startsWith("$2").isNotEqualTo("Senha123");
        assertThat(passwordEncoder.matches("Senha123", hash)).isTrue();
    }

    @Test
    @DisplayName("Segredo JWT curto impede a aplicação de subir")
    void segredoCurtoFalha() {
        assertThatThrownBy(() -> new JwtProperties("curto", "mao-de-obra", null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SEGREDO");
    }

    private String token(String perfil) {
        return gerar(jwtEncoder, perfil, "mao-de-obra", Instant.now().plus(15, ChronoUnit.MINUTES));
    }

    private static String gerar(JwtEncoder encoder, String perfil, String emissor, Instant expiraEm) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(emissor)
                .subject("1")
                .issuedAt(expiraEm.minus(15, ChronoUnit.MINUTES))
                .expiresAt(expiraEm)
                .claim(SegurancaConfig.CLAIM_PERFIL, perfil)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
