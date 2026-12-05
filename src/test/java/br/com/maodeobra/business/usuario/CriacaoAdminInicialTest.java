package br.com.maodeobra.business.usuario;

import br.com.maodeobra.config.AdminInicialProperties;
import br.com.maodeobra.entity.enums.Perfil;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RN-001-05: criação do primeiro administrador ao subir a aplicação. */
class CriacaoAdminInicialTest {

    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final UsuarioService usuarioService = mock(UsuarioService.class);

    @Test
    @DisplayName("Cria o admin quando configurado e ainda não existe nenhum")
    void criaAdmin() {
        executar(new AdminInicialProperties("admin@maodeobra.com", "Administrador", "Admin12345"));

        verify(usuarioService).criarAdmin("Administrador", "admin@maodeobra.com", "Admin12345");
    }

    @Test
    @DisplayName("Sem ADMIN_EMAIL, não cria nada")
    void semConfiguracao() {
        executar(new AdminInicialProperties(" ", "Administrador", "Admin12345"));

        verify(usuarioService, never()).criarAdmin(any(), any(), any());
    }

    @Test
    @DisplayName("Já existindo um admin, não cria outro")
    void jaExisteAdmin() {
        when(usuarioRepository.existsByPerfil(Perfil.ADMIN)).thenReturn(true);

        executar(new AdminInicialProperties("admin@maodeobra.com", "Administrador", "Admin12345"));

        verify(usuarioService, never()).criarAdmin(any(), any(), any());
    }

    @Test
    @DisplayName("E-mail já usado por um cliente: não promove nem cria")
    void emailJaUsado() {
        when(usuarioRepository.existsByEmail("admin@maodeobra.com")).thenReturn(true);

        executar(new AdminInicialProperties(" Admin@MaoDeObra.com ", "Administrador", "Admin12345"));

        verify(usuarioService, never()).criarAdmin(any(), any(), any());
    }

    @Test
    @DisplayName("Senha fraca impede a aplicação de subir, com mensagem clara")
    void senhaFraca() {
        when(usuarioService.criarAdmin(any(), any(), any()))
                .thenThrow(new DadosInvalidosException("A senha deve ter no mínimo 8 caracteres"));

        assertThatThrownBy(() -> executar(new AdminInicialProperties("admin@maodeobra.com", "Administrador", "123")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_SENHA")
                .hasMessageContaining("8 caracteres");
    }

    private void executar(AdminInicialProperties propriedades) {
        new CriacaoAdminInicial(propriedades, usuarioRepository, usuarioService).run(null);
    }
}
