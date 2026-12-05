package br.com.maodeobra.controller;

import br.com.maodeobra.config.JwtConfig;
import br.com.maodeobra.config.SegurancaConfig;
import br.com.maodeobra.config.TempoConfig;
import br.com.maodeobra.mapper.ComparacaoMapper;
import br.com.maodeobra.mapper.CotacaoMapper;
import br.com.maodeobra.mapper.DashboardMapper;
import br.com.maodeobra.mapper.EmpresaMapper;
import br.com.maodeobra.mapper.PropostaMapper;
import br.com.maodeobra.mapper.RegiaoMapper;
import br.com.maodeobra.mapper.UsuarioMapper;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * O que os testes de controller precisam além do controller: segurança, relógio e mappers reais.
 * Os serviços são simulados em cada teste com {@code @MockitoBean}.
 */
@TestConfiguration
@Import({SegurancaConfig.class, JwtConfig.class, TempoConfig.class,
        UsuarioMapper.class, RegiaoMapper.class, EmpresaMapper.class, CotacaoMapper.class,
        PropostaMapper.class, ComparacaoMapper.class, DashboardMapper.class})
public class ConfigTesteWeb {

    public static final String SEGREDO = "app.seguranca.jwt.segredo=segredo-de-teste-com-mais-de-32-caracteres";

    /** Usuário logado com o perfil CLIENTE e o id informado no claim "sub". */
    public static RequestPostProcessor cliente(long id) {
        return comPerfil(id, "CLIENTE");
    }

    public static RequestPostProcessor admin(long id) {
        return comPerfil(id, "ADMIN");
    }

    private static RequestPostProcessor comPerfil(long id, String perfil) {
        return jwt()
                .jwt(token -> token.subject(String.valueOf(id)).claim(SegurancaConfig.CLAIM_PERFIL, perfil))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
