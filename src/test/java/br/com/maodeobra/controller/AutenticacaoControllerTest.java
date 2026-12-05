package br.com.maodeobra.controller;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.autenticacao.AutenticacaoService;
import br.com.maodeobra.business.autenticacao.TokensAutenticacao;
import br.com.maodeobra.exception.CredenciaisInvalidasException;
import br.com.maodeobra.exception.MuitasTentativasException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spec 001 pela API. */
@WebMvcTest(AutenticacaoController.class)
@Import(ConfigTesteWeb.class)
@TestPropertySource(properties = ConfigTesteWeb.SEGREDO)
class AutenticacaoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AutenticacaoService autenticacaoService;

    @Test
    @DisplayName("CA-001-01: cadastro público cria cliente e não devolve a senha")
    void cadastro() throws Exception {
        when(autenticacaoService.cadastrarCliente("Ana", "ana@exemplo.com", "Senha123")).thenReturn(Fixtures.cliente(1));

        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Ana", "email": "ana@exemplo.com", "senha": "Senha123"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    @DisplayName("CA-001-03: senha fora da regra responde 400 com o campo")
    void cadastroComSenhaFraca() throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Ana", "email": "ana@exemplo.com", "senha": "12345678"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.campos[0].campo").value("senha"));
    }

    @Test
    @DisplayName("CA-001-04: login devolve tokens do tipo Bearer")
    void login() throws Exception {
        Instant expira = Instant.parse("2026-12-05T15:15:00Z");
        when(autenticacaoService.login("ana@exemplo.com", "Senha123"))
                .thenReturn(new TokensAutenticacao("access", expira, "refresh", expira));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ana@exemplo.com", "senha": "Senha123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.accessTokenExpiraEm").value("2026-12-05T15:15:00Z"));
    }

    @Test
    @DisplayName("Login errado responde 401 e login bloqueado responde 429 (CA-001-05)")
    void loginComErro() throws Exception {
        when(autenticacaoService.login("ana@exemplo.com", "errada123"))
                .thenThrow(new CredenciaisInvalidasException("E-mail ou senha inválidos"));
        when(autenticacaoService.login("ana@exemplo.com", "Senha123"))
                .thenThrow(new MuitasTentativasException("Login bloqueado"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ana@exemplo.com", "senha": "errada123"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ana@exemplo.com", "senha": "Senha123"}"""))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("Logout exige login")
    void logoutExigeLogin() throws Exception {
        mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "abc"}"""))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/logout").with(ConfigTesteWeb.cliente(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "abc"}"""))
                .andExpect(status().isNoContent());
        verify(autenticacaoService).logout("abc");
    }
}
