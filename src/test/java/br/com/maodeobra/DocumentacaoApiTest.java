package br.com.maodeobra;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe a aplicação inteira e confere o Swagger e o admin inicial.
 * Precisa de PostgreSQL (roda no GitHub Actions, como o MaoDeObraApplicationTests).
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.seguranca.jwt.segredo=segredo-de-teste-com-mais-de-32-caracteres",
        "app.admin-inicial.email=admin-teste@maodeobra.com",
        "app.admin-inicial.senha=AdminTeste123"
})
class DocumentacaoApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("A especificação OpenAPI é pública e declara o token Bearer")
    void especificacaoOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Mão de Obra — API"))
                .andExpect(jsonPath("$.components.securitySchemes.token.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/cotacoes'].post").exists());
    }

    @Test
    @DisplayName("A raiz leva ao Swagger UI, que é público")
    void swaggerUi() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/swagger-ui.html"));
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    }
}
