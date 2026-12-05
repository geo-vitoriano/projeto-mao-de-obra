package br.com.maodeobra.business.autenticacao;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.usuario.UsuarioService;
import br.com.maodeobra.config.JwtProperties;
import br.com.maodeobra.entity.RefreshToken;
import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.exception.CredenciaisInvalidasException;
import br.com.maodeobra.exception.MuitasTentativasException;
import br.com.maodeobra.repository.RefreshTokenRepository;
import br.com.maodeobra.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static br.com.maodeobra.business.Fixtures.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spec 001: login, bloqueio por tentativas, renovação e logout. */
class AutenticacaoServiceTest {

    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final JwtEncoder jwtEncoder = mock(JwtEncoder.class);
    private final JwtProperties jwtProperties = new JwtProperties(
            "segredo-de-teste-com-mais-de-32-caracteres", "mao-de-obra", Duration.ofMinutes(15), Duration.ofDays(7));

    private AutenticacaoService service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        service = new AutenticacaoService(mock(UsuarioService.class), usuarioRepository, refreshTokenRepository,
                passwordEncoder, jwtEncoder, jwtProperties, Fixtures.relogio());
        when(jwtEncoder.encode(any())).thenReturn(
                Jwt.withTokenValue("access-token").header("alg", "HS256").claim("sub", "1").build());

        usuario = Fixtures.cliente(1);
        usuario.setSenhaHash(passwordEncoder.encode("Senha123"));
        when(usuarioRepository.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(usuario));
    }

    @Test
    @DisplayName("CA-001-04: login correto devolve access token e refresh token")
    void loginCorreto() {
        TokensAutenticacao tokens = service.login(" ANA@exemplo.com ", "Senha123");

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        assertThat(tokens.accessTokenExpiraEm()).isEqualTo(AGORA.plus(Duration.ofMinutes(15)));
        assertThat(tokens.refreshToken()).isNotBlank();
        assertThat(tokens.refreshTokenExpiraEm()).isEqualTo(AGORA.plus(Duration.ofDays(7)));

        ArgumentCaptor<RefreshToken> salvo = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(salvo.capture());
        assertThat(salvo.getValue().getTokenHash())
                .isEqualTo(AutenticacaoService.hash(tokens.refreshToken()))
                .isNotEqualTo(tokens.refreshToken());
    }

    @Test
    @DisplayName("Senha errada conta uma tentativa")
    void senhaErrada() {
        assertThatThrownBy(() -> service.login("ana@exemplo.com", "errada123"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos");
        assertThat(usuario.getTentativasLoginFalhas()).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-001-05: após 5 erros, até a senha correta é bloqueada (429)")
    void bloqueioAposCincoErros() {
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.login("ana@exemplo.com", "errada123"))
                    .isInstanceOf(CredenciaisInvalidasException.class);
        }
        assertThat(usuario.getBloqueadoAte()).isEqualTo(AGORA.plus(Duration.ofMinutes(15)));

        assertThatThrownBy(() -> service.login("ana@exemplo.com", "Senha123"))
                .isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    @DisplayName("Erros com mais de 15 minutos não contam para o bloqueio")
    void falhasAntigasNaoContam() {
        usuario.setTentativasLoginFalhas(4);
        usuario.setUltimaFalhaLoginEm(AGORA.minus(Duration.ofMinutes(16)));

        assertThatThrownBy(() -> service.login("ana@exemplo.com", "errada123"))
                .isInstanceOf(CredenciaisInvalidasException.class);

        assertThat(usuario.getTentativasLoginFalhas()).isEqualTo(1);
        assertThat(usuario.getBloqueadoAte()).isNull();
    }

    @Test
    @DisplayName("Login correto zera o contador de tentativas")
    void loginZeraContador() {
        usuario.setTentativasLoginFalhas(3);
        usuario.setUltimaFalhaLoginEm(AGORA.minus(Duration.ofMinutes(1)));

        service.login("ana@exemplo.com", "Senha123");

        assertThat(usuario.getTentativasLoginFalhas()).isZero();
        assertThat(usuario.getUltimaFalhaLoginEm()).isNull();
    }

    @Test
    @DisplayName("E-mail desconhecido e usuário inativo recebem a mesma resposta")
    void emailDesconhecidoOuInativo() {
        assertThatThrownBy(() -> service.login("outra@exemplo.com", "Senha123"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos");

        usuario.setAtivo(false);
        assertThatThrownBy(() -> service.login("ana@exemplo.com", "Senha123"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos");
    }

    @Test
    @DisplayName("RF-001-03: renovação troca o refresh token e revoga o anterior")
    void renovacao() {
        RefreshToken atual = refreshToken(AGORA.plus(Duration.ofDays(3)), null);

        TokensAutenticacao novos = service.renovar("token-atual");

        assertThat(atual.getRevogadoEm()).isEqualTo(AGORA);
        assertThat(novos.refreshToken()).isNotEqualTo("token-atual");
        assertThat(novos.accessToken()).isEqualTo("access-token");
    }

    @Test
    @DisplayName("Reuso de refresh token já trocado revoga todas as sessões")
    void reusoDeTokenRevogado() {
        refreshToken(AGORA.plus(Duration.ofDays(3)), AGORA.minus(Duration.ofHours(1)));

        assertThatThrownBy(() -> service.renovar("token-atual"))
                .isInstanceOf(CredenciaisInvalidasException.class);
        verify(refreshTokenRepository).revogarTodosDoUsuario(1L, AGORA);
    }

    @Test
    @DisplayName("Refresh token expirado é rejeitado")
    void refreshTokenExpirado() {
        refreshToken(AGORA.minus(Duration.ofMinutes(1)), null);

        assertThatThrownBy(() -> service.renovar("token-atual"))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    @DisplayName("RF-001-04: logout revoga o refresh token")
    void logout() {
        RefreshToken atual = refreshToken(AGORA.plus(Duration.ofDays(3)), null);

        service.logout("token-atual");

        assertThat(atual.getRevogadoEm()).isEqualTo(AGORA);
    }

    private RefreshToken refreshToken(Instant expiraEm, Instant revogadoEm) {
        RefreshToken token = new RefreshToken();
        token.setUsuario(usuario);
        token.setTokenHash(AutenticacaoService.hash("token-atual"));
        token.setExpiraEm(expiraEm);
        token.setRevogadoEm(revogadoEm);
        when(refreshTokenRepository.findByTokenHash(AutenticacaoService.hash("token-atual")))
                .thenReturn(Optional.of(token));
        return token;
    }
}
