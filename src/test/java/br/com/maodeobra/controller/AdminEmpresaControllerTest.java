package br.com.maodeobra.controller;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.empresa.EmpresaService;
import br.com.maodeobra.business.empresa.FiltroEmpresas;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.exception.ConflitoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static br.com.maodeobra.controller.ConfigTesteWeb.admin;
import static br.com.maodeobra.controller.ConfigTesteWeb.cliente;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spec 002 pela API. */
@WebMvcTest(AdminEmpresaController.class)
@Import(ConfigTesteWeb.class)
@TestPropertySource(properties = ConfigTesteWeb.SEGREDO)
class AdminEmpresaControllerTest {

    private static final String EMPRESA = """
            {
              "razaoSocial": "Alfa Construções Ltda",
              "nomeFantasia": "Alfa",
              "cnpj": "11.222.333/0001-81",
              "email": "contato@alfa.com",
              "telefone": "(85) 99999-0000",
              "regiaoIds": [1]
            }""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private EmpresaService empresaService;

    @Test
    @DisplayName("RF-002-05: lista com filtros e paginação ordenada por nome")
    void lista() throws Exception {
        Empresa alfa = Fixtures.empresa(1, "Alfa", Fixtures.regiao(1, "Fortaleza"));
        when(empresaService.listar(any(), any())).thenReturn(new PageImpl<>(List.of(alfa), PageRequest.of(0, 20), 1));

        mvc.perform(get("/api/admin/empresas").param("regiaoId", "1").param("termo", "alfa").with(admin(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[0].cnpj").value("11222333000181"))
                .andExpect(jsonPath("$.conteudo[0].regioes[0].cidade").value("Fortaleza"))
                .andExpect(jsonPath("$.totalElementos").value(1));

        ArgumentCaptor<FiltroEmpresas> filtro = ArgumentCaptor.forClass(FiltroEmpresas.class);
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        verify(empresaService).listar(filtro.capture(), pagina.capture());
        assertThat(filtro.getValue()).isEqualTo(new FiltroEmpresas(1L, null, "alfa"));
        assertThat(pagina.getValue().getSort().getOrderFor("nomeFantasia")).isNotNull();
    }

    @Test
    @DisplayName("CA-001-06: CLIENTE não acessa a administração (403)")
    void clienteNaoAcessa() throws Exception {
        mvc.perform(get("/api/admin/empresas").with(cliente(10))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CA-002-01: cria empresa e responde 201")
    void criaEmpresa() throws Exception {
        when(empresaService.criar(any())).thenReturn(Fixtures.empresa(5, "Alfa", Fixtures.regiao(1, "Fortaleza")));

        mvc.perform(post("/api/admin/empresas").with(admin(1)).contentType(MediaType.APPLICATION_JSON).content(EMPRESA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.ativa").value(true));
    }

    @Test
    @DisplayName("CA-002-03: CNPJ repetido responde 409")
    void cnpjRepetido() throws Exception {
        when(empresaService.criar(any())).thenThrow(new ConflitoException("CNPJ já cadastrado"));

        mvc.perform(post("/api/admin/empresas").with(admin(1)).contentType(MediaType.APPLICATION_JSON).content(EMPRESA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("CNPJ já cadastrado"));
    }

    @Test
    @DisplayName("CA-002-04: empresa sem região responde 400")
    void semRegiao() throws Exception {
        mvc.perform(post("/api/admin/empresas").with(admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content(EMPRESA.replace("[1]", "[]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].mensagem").value("Informe ao menos uma região de atuação"));
    }
}
