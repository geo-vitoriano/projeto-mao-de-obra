package br.com.maodeobra.business.usuario;

import br.com.maodeobra.config.AdminInicialProperties;
import br.com.maodeobra.entity.enums.Perfil;
import br.com.maodeobra.exception.NegocioException;
import br.com.maodeobra.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro ADMIN ao subir a aplicação (RN-001-05), para que o sistema possa ser usado
 * sem mexer direto no banco. Não faz nada se ADMIN_EMAIL estiver vazio ou se já existir um ADMIN.
 * Dados inválidos (por exemplo, senha fraca) impedem a aplicação de subir, com a mensagem do erro.
 */
@Component
@EnableConfigurationProperties(AdminInicialProperties.class)
public class CriacaoAdminInicial implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CriacaoAdminInicial.class);

    private final AdminInicialProperties propriedades;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;

    public CriacaoAdminInicial(AdminInicialProperties propriedades,
                               UsuarioRepository usuarioRepository,
                               UsuarioService usuarioService) {
        this.propriedades = propriedades;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!propriedades.configurado()) {
            LOG.info("Admin inicial não configurado (ADMIN_EMAIL vazio): nenhum administrador foi criado");
            return;
        }
        if (usuarioRepository.existsByPerfil(Perfil.ADMIN)) {
            LOG.info("Já existe um administrador: admin inicial ignorado");
            return;
        }
        if (usuarioRepository.existsByEmail(UsuarioService.normalizarEmail(propriedades.email()))) {
            LOG.warn("O e-mail do admin inicial ({}) já pertence a outro usuário: nenhum administrador foi criado",
                    propriedades.email());
            return;
        }
        try {
            usuarioService.criarAdmin(propriedades.nome(), propriedades.email(), propriedades.senha());
        } catch (NegocioException e) {
            throw new IllegalStateException("Admin inicial inválido (verifique ADMIN_EMAIL, ADMIN_NOME e ADMIN_SENHA): "
                    + e.getMessage(), e);
        }
        LOG.info("Administrador inicial criado: {}", propriedades.email());
    }
}
