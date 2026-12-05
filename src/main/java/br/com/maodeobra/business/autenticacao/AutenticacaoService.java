package br.com.maodeobra.business.autenticacao;

import br.com.maodeobra.business.usuario.UsuarioService;
import br.com.maodeobra.config.JwtConfig;
import br.com.maodeobra.config.JwtProperties;
import br.com.maodeobra.config.SegurancaConfig;
import br.com.maodeobra.entity.RefreshToken;
import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.Perfil;
import br.com.maodeobra.exception.CredenciaisInvalidasException;
import br.com.maodeobra.exception.MuitasTentativasException;
import br.com.maodeobra.repository.RefreshTokenRepository;
import br.com.maodeobra.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Cadastro público, login, renovação e logout (spec 001).
 * <ul>
 *   <li>Access token JWT de 15 minutos e refresh token de 7 dias (RN-001-04).</li>
 *   <li>O refresh token é trocado a cada renovação; só o hash SHA-256 fica no banco.</li>
 *   <li>Reuso de um refresh token já trocado revoga todas as sessões do usuário (indício de roubo).</li>
 *   <li>5 tentativas erradas em 15 minutos bloqueiam o login por 15 minutos (RN-001-06).</li>
 * </ul>
 */
@Service
public class AutenticacaoService {

    static final int MAXIMO_TENTATIVAS = 5;
    static final Duration JANELA_TENTATIVAS = Duration.ofMinutes(15);
    static final Duration DURACAO_BLOQUEIO = Duration.ofMinutes(15);
    static final int BYTES_REFRESH_TOKEN = 32;
    static final String CLAIM_NOME = "nome";

    private static final String MENSAGEM_LOGIN_INVALIDO = "E-mail ou senha inválidos";
    private static final String MENSAGEM_SESSAO_INVALIDA = "Sessão inválida. Faça login novamente.";

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** Hash usado quando o e-mail não existe, para que a resposta leve o mesmo tempo. */
    private final String hashFicticio;

    public AutenticacaoService(UsuarioService usuarioService,
                               UsuarioRepository usuarioRepository,
                               RefreshTokenRepository refreshTokenRepository,
                               PasswordEncoder passwordEncoder,
                               JwtEncoder jwtEncoder,
                               JwtProperties jwtProperties,
                               Clock clock) {
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
        this.hashFicticio = passwordEncoder.encode("senha-ficticia-para-tempo-constante");
    }

    /** RF-001-01: o cadastro público sempre cria um CLIENTE. */
    @Transactional
    public Usuario cadastrarCliente(String nome, String email, String senha) {
        return usuarioService.criar(nome, email, senha, Perfil.CLIENTE);
    }

    /**
     * RF-001-02. A falha de login é gravada mesmo com a exceção (noRollbackFor),
     * senão o contador de tentativas nunca avançaria.
     */
    @Transactional(noRollbackFor = CredenciaisInvalidasException.class)
    public TokensAutenticacao login(String email, String senha) {
        Instant agora = clock.instant();
        Optional<Usuario> encontrado = usuarioRepository.findByEmail(UsuarioService.normalizarEmail(email));

        if (encontrado.isEmpty()) {
            passwordEncoder.matches(senha == null ? "" : senha, hashFicticio);
            throw new CredenciaisInvalidasException(MENSAGEM_LOGIN_INVALIDO);
        }

        Usuario usuario = encontrado.get();
        if (usuario.isBloqueado(agora)) {
            throw new MuitasTentativasException(
                    "Login bloqueado por excesso de tentativas. Tente novamente em alguns minutos.");
        }
        if (!usuario.isAtivo() || senha == null || !passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            registrarFalha(usuario, agora);
            throw new CredenciaisInvalidasException(MENSAGEM_LOGIN_INVALIDO);
        }

        usuario.setTentativasLoginFalhas(0);
        usuario.setUltimaFalhaLoginEm(null);
        usuario.setBloqueadoAte(null);
        return emitirTokens(usuario, agora);
    }

    /** RF-001-03: troca o refresh token por um novo par de tokens. */
    @Transactional(noRollbackFor = CredenciaisInvalidasException.class)
    public TokensAutenticacao renovar(String refreshToken) {
        Instant agora = clock.instant();
        RefreshToken atual = buscarRefreshToken(refreshToken)
                .orElseThrow(() -> new CredenciaisInvalidasException(MENSAGEM_SESSAO_INVALIDA));

        if (atual.getRevogadoEm() != null) {
            // Token já trocado sendo usado de novo: alguém pode ter copiado. Encerra todas as sessões.
            refreshTokenRepository.revogarTodosDoUsuario(atual.getUsuario().getId(), agora);
            throw new CredenciaisInvalidasException(MENSAGEM_SESSAO_INVALIDA);
        }
        if (!atual.isValido(agora) || !atual.getUsuario().isAtivo()) {
            throw new CredenciaisInvalidasException(MENSAGEM_SESSAO_INVALIDA);
        }

        atual.setRevogadoEm(agora);
        return emitirTokens(atual.getUsuario(), agora);
    }

    /** RF-001-04: invalida o refresh token. Não falha se o token já for inválido. */
    @Transactional
    public void logout(String refreshToken) {
        buscarRefreshToken(refreshToken)
                .filter(token -> token.getRevogadoEm() == null)
                .ifPresent(token -> token.setRevogadoEm(clock.instant()));
    }

    private void registrarFalha(Usuario usuario, Instant agora) {
        Instant ultimaFalha = usuario.getUltimaFalhaLoginEm();
        if (ultimaFalha == null || ultimaFalha.isBefore(agora.minus(JANELA_TENTATIVAS))) {
            usuario.setTentativasLoginFalhas(0);
        }
        usuario.setTentativasLoginFalhas(usuario.getTentativasLoginFalhas() + 1);
        usuario.setUltimaFalhaLoginEm(agora);

        if (usuario.getTentativasLoginFalhas() >= MAXIMO_TENTATIVAS) {
            usuario.setBloqueadoAte(agora.plus(DURACAO_BLOQUEIO));
            usuario.setTentativasLoginFalhas(0);
            usuario.setUltimaFalhaLoginEm(null);
        }
    }

    private TokensAutenticacao emitirTokens(Usuario usuario, Instant agora) {
        Instant expiraAccess = agora.plus(jwtProperties.validadeAccessToken());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.emissor())
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(agora)
                .expiresAt(expiraAccess)
                .claim(SegurancaConfig.CLAIM_PERFIL, usuario.getPerfil().name())
                .claim(CLAIM_NOME, usuario.getNome())
                .build();
        JwsHeader cabecalho = JwsHeader.with(JwtConfig.ALGORITMO).build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();

        String refreshToken = gerarRefreshToken();
        Instant expiraRefresh = agora.plus(jwtProperties.validadeRefreshToken());
        RefreshToken registro = new RefreshToken();
        registro.setUsuario(usuario);
        registro.setTokenHash(hash(refreshToken));
        registro.setExpiraEm(expiraRefresh);
        refreshTokenRepository.save(registro);

        return new TokensAutenticacao(accessToken, expiraAccess, refreshToken, expiraRefresh);
    }

    private Optional<RefreshToken> buscarRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return Optional.empty();
        }
        return refreshTokenRepository.findByTokenHash(hash(refreshToken));
    }

    private String gerarRefreshToken() {
        byte[] bytes = new byte[BYTES_REFRESH_TOKEN];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }
}
