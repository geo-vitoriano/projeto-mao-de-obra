package br.com.maodeobra.controller;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.cotacao.CotacaoService;
import br.com.maodeobra.business.cotacao.NovaCotacao;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static br.com.maodeobra.controller.ConfigTesteWeb.admin;
import static br.com.maodeobra.controller.ConfigTesteWeb.cliente;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spec 003 pela API. */
@WebMvcTest(CotacaoController.class)
@Import(ConfigTesteWeb.class)
@TestPropertySource(properties = ConfigTesteWeb.SEGREDO)
class CotacaoControllerTest {

    private static final String COTACAO_VALIDA = """
            {
              "tipoServico": "REFORMA",
              "tipoImovel": "CASA",
              "regiaoId": 1,
              "areaM2": 80,
              "descricao": "Reforma completa da cozinha e de dois banheiros.",
              "preferencias": {"marcas": ["Tigre", "Deca"], "prazoMaximoObraDias": 60, "formaPagamento": "PARCELADO"}
            }""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CotacaoService cotacaoService;

    @Test
    @DisplayName("CA-003-01: cria cotação do cliente logado e responde 201")
    void criaCotacao() throws Exception {
        var cotacaoCriada = cotacao(); cotacaoCriada.setPrazoPropostasAte(java.time.Instant.now().plus(java.time.Duration.ofDays(7))); when(cotacaoService.criar(eq(10L), any())).thenReturn(cotacaoCriada);

        mvc.perform(post("/api/cotacoes").with(cliente(10)).contentType(MediaType.APPLICATION_JSON).content(COTACAO_VALIDA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.situacao").value("ABERTA"))
                .andExpect(jsonPath("$.regiao.cidade").value("Fortaleza"))
                .andExpect(jsonPath("$.pesos.preco").value(50))
                .andExpect(jsonPath("$.pesos.somaCem").doesNotExist())
                .andExpect(jsonPath("$.prazoPropostasEncerrado").value(false));

        ArgumentCaptor<NovaCotacao> nova = ArgumentCaptor.forClass(NovaCotacao.class);
        verify(cotacaoService).criar(eq(10L), nova.capture());
        assertThat(nova.getValue().marcasPreferidas()).containsExactlyInAnyOrder("Tigre", "Deca");
        assertThat(nova.getValue().pesos()).isNull();
    }

    @Test
    @DisplayName("CA-003-03 e CA-005-03: área 0 e pesos que não somam 100 respondem 400 com os campos")
    void validacao() throws Exception {
        String invalida = COTACAO_VALIDA.replace("\"areaM2\": 80", "\"areaM2\": 0")
                .replace("\"regiaoId\": 1,", "\"regiaoId\": 1, \"pesos\": {\"preco\": 50, \"prazo\": 25, \"pagamento\": 10, \"marca\": 5},");

        mvc.perform(post("/api/cotacoes").with(cliente(10)).contentType(MediaType.APPLICATION_JSON).content(invalida))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo").value(hasItems("areaM2", "pesos.somaCem")))
                .andExpect(jsonPath("$.campos[*].mensagem").value(hasItems(
                        "A área deve ser maior que 0", "A soma dos pesos deve ser 100")));
    }

    @Test
    @DisplayName("JSON malformado também responde no formato Problem Details")
    void jsonMalformado() throws Exception {
        mvc.perform(post("/api/cotacoes").with(cliente(10)).contentType(MediaType.APPLICATION_JSON).content("{ isso não é json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Sem login responde 401; ADMIN não cria cotação (403)")
    void permissoes() throws Exception {
        mvc.perform(post("/api/cotacoes").contentType(MediaType.APPLICATION_JSON).content(COTACAO_VALIDA))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/cotacoes").with(admin(1)).contentType(MediaType.APPLICATION_JSON).content(COTACAO_VALIDA))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CA-003-02: regra de negócio responde 422 com a mensagem")
    void regraNegocio() throws Exception {
        when(cotacaoService.criar(eq(10L), any()))
                .thenThrow(new RegraNegocioException("Não há empresas atendendo esta região"));

        mvc.perform(post("/api/cotacoes").with(cliente(10)).contentType(MediaType.APPLICATION_JSON).content(COTACAO_VALIDA))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Não há empresas atendendo esta região"));
    }

    @Test
    @DisplayName("CA-003-07: cotação de outro cliente responde 404")
    void cotacaoDeOutroCliente() throws Exception {
        when(cotacaoService.buscarDoCliente(10L, 42L)).thenThrow(new RecursoNaoEncontradoException("Cotação não encontrada"));

        mvc.perform(get("/api/cotacoes/42").with(cliente(10)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Cotação não encontrada"));
    }

    @Test
    @DisplayName("RNF-16: lista paginada, com no máximo 100 itens por página")
    void listaPaginada() throws Exception {
        when(cotacaoService.listarDoCliente(eq(10L), isNull(), any()))
                .thenReturn(new PageImpl<>(List.of(cotacao()), Pageable.ofSize(100), 1));

        mvc.perform(get("/api/cotacoes").param("size", "500").with(cliente(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[0].id").value(50))
                .andExpect(jsonPath("$.totalElementos").value(1));

        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        verify(cotacaoService).listarDoCliente(eq(10L), isNull(), pagina.capture());
        assertThat(pagina.getValue().getPageSize()).isEqualTo(100);
    }

    private static Cotacao cotacao() {
        return Fixtures.cotacaoAberta(50, Fixtures.cliente(10), Fixtures.regiao(1, "Fortaleza"));
    }
}
