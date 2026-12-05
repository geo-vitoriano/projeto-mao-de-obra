package br.com.maodeobra.business.usuario;

import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.Perfil;
import br.com.maodeobra.exception.ConflitoException;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.repository.RefreshTokenRepository;
import br.com.maodeobra.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;

/** Cadastro e dados dos usuários (spec 001: RF-001-01, RF-001-06, RN-001-01 a RN-001-05). */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    static final int TAMANHO_MAXIMO_NOME = 120;
    static final int TAMANHO_MAXIMO_EMAIL = 160;

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RefreshTokenRepository refreshTokenRepository,
                          PasswordEncoder passwordEncoder,
                          Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    /** Cria um usuário. O cadastro público usa o perfil CLIENTE; ADMIN só é criado por outro admin (RN-001-05). */
    @Transactional
    public Usuario criar(String nome, String email, String senha, Perfil perfil) {
        String nomeValido = validarNome(nome);
        String emailValido = validarEmail(email);
        PoliticaSenha.validar(senha);

        if (usuarioRepository.existsByEmail(emailValido)) {
            throw new ConflitoException("E-mail já cadastrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(nomeValido);
        usuario.setEmail(emailValido);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setPerfil(perfil);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario criarAdmin(String nome, String email, String senha) {
        return criar(nome, email, senha, Perfil.ADMIN);
    }

    /**
     * Altera o nome e, se informada, a senha (RF-001-06). Trocar a senha exige a senha atual
     * e encerra as outras sessões do usuário.
     */
    @Transactional
    public Usuario atualizar(Long id, String nome, String senhaAtual, String novaSenha) {
        Usuario usuario = buscar(id);
        if (nome != null) {
            usuario.setNome(validarNome(nome));
        }
        if (novaSenha != null) {
            if (senhaAtual == null || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
                throw new DadosInvalidosException("Senha atual incorreta");
            }
            PoliticaSenha.validar(novaSenha);
            usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
            refreshTokenRepository.revogarTodosDoUsuario(usuario.getId(), clock.instant());
        }
        return usuario;
    }

    /** Minúsculas e sem espaços nas pontas (RN-001-01). Nulo vira vazio. */
    public static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String validarNome(String nome) {
        String limpo = nome == null ? "" : nome.trim();
        if (limpo.isEmpty() || limpo.length() > TAMANHO_MAXIMO_NOME) {
            throw new DadosInvalidosException("Informe um nome com até " + TAMANHO_MAXIMO_NOME + " caracteres");
        }
        return limpo;
    }

    private static String validarEmail(String email) {
        String normalizado = normalizarEmail(email);
        int arroba = normalizado.indexOf('@');
        if (arroba < 1 || arroba == normalizado.length() - 1 || normalizado.length() > TAMANHO_MAXIMO_EMAIL) {
            throw new DadosInvalidosException("E-mail inválido");
        }
        return normalizado;
    }
}
