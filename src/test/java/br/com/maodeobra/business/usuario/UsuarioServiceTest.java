package br.com.maodeobra.business.usuario;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.Perfil;
import br.com.maodeobra.exception.ConflitoException;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.repository.RefreshTokenRepository;
import br.com.maodeobra.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spec 001: cadastro e alteração de usuários. */
class UsuarioServiceTest {

    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private UsuarioService service;

    @BeforeEach
    void preparar() {
        service = new UsuarioService(usuarioRepository, refreshTokenRepository, passwordEncoder, Fixtures.relogio());
        when(usuarioRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    @DisplayName("CA-001-01: cria cliente com e-mail normalizado e senha em hash")
    void criaCliente() {
        Usuario usuario = service.criar("  Ana ", " Ana@Exemplo.com ", "Senha123", Perfil.CLIENTE);

        assertThat(usuario.getNome()).isEqualTo("Ana");
        assertThat(usuario.getEmail()).isEqualTo("ana@exemplo.com");
        assertThat(usuario.getPerfil()).isEqualTo(Perfil.CLIENTE);
        assertThat(usuario.getSenhaHash()).isNotEqualTo("Senha123");
        assertThat(passwordEncoder.matches("Senha123", usuario.getSenhaHash())).isTrue();
    }

    @Test
    @DisplayName("CA-001-02: e-mail já cadastrado, sem diferença de maiúsculas")
    void emailDuplicado() {
        when(usuarioRepository.existsByEmail("ana@exemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> service.criar("Ana", "ANA@exemplo.com", "Senha123", Perfil.CLIENTE))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("E-mail já cadastrado");
    }

    @Test
    @DisplayName("CA-001-03: senha fora da regra")
    void senhaFraca() {
        assertThatThrownBy(() -> service.criar("Ana", "ana@exemplo.com", "12345678", Perfil.CLIENTE))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("8 caracteres");
    }

    @Test
    @DisplayName("Trocar a senha exige a senha atual e encerra as outras sessões")
    void trocaSenha() {
        Usuario usuario = Fixtures.cliente(1);
        usuario.setSenhaHash(passwordEncoder.encode("Senha123"));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.atualizar(1L, null, "errada1", "NovaSenha9"))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("Senha atual incorreta");
        verify(refreshTokenRepository, never()).revogarTodosDoUsuario(any(), any());

        service.atualizar(1L, "Ana Maria", "Senha123", "NovaSenha9");

        assertThat(usuario.getNome()).isEqualTo("Ana Maria");
        assertThat(passwordEncoder.matches("NovaSenha9", usuario.getSenhaHash())).isTrue();
        verify(refreshTokenRepository).revogarTodosDoUsuario(1L, Fixtures.AGORA);
    }
}
