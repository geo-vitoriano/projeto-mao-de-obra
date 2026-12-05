package br.com.maodeobra.controller;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.Fixtures.Cenario;
import br.com.maodeobra.business.comparacao.ComparacaoService;
import br.com.maodeobra.business.comparacao.DetalheProposta;
import br.com.maodeobra.business.comparacao.EscolhaRealizada;
import br.com.maodeobra.business.comparacao.FiltroPropostas;
import br.com.maodeobra.business.comparacao.OrdenacaoPropostas;
import br.com.maodeobra.business.dashboard.DashboardService;
import br.com.maodeobra.business.indicacao.CalculadoraIndicacao;
import br.com.maodeobra.business.indicacao.PreferenciasIndicacao;
import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static br.com.maodeobra.controller.ConfigTesteWeb.cliente;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Specs 005 e 006 pela API, com o cenário Alfa, Beta e Gama. */
@WebMvcTest(ComparacaoController.class)
@Import(ConfigTesteWeb.class)
@TestPropertySource(properties = ConfigTesteWeb.SEGREDO)
class ComparacaoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ComparacaoService comparacaoService;

    @MockitoBean
    private DashboardService dashboardService;

    private Cenario c;
    private List<ResultadoIndicacao> ranking;

    @BeforeEach
    void preparar() {
        c = Cenario.criar();
        ranking = new CalculadoraIndicacao().calcular(
                List.of(c.alfa(), c.beta(), c.gama()), PreferenciasIndicacao.de(c.cotacao()), Fixtures.HOJE);
    }

    @Test
    @DisplayName("Contrato da spec 005: ranking com notas e pesos, sem contatos da empresa")
    void ranking() throws Exception {
        when(comparacaoService.listarPropostas(eq(10L), eq(50L), any())).thenReturn(ranking);

        mvc.perform(get("/api/cotacoes/50/propostas").param("ordenarPor", "PRECO").with(cliente(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].empresa.nomeFantasia").value("Alfa"))
                .andExpect(jsonPath("$[0].posicao").value(1))
                .andExpect(jsonPath("$[0].recomendada").value(true))
                .andExpect(jsonPath("$[0].notaFinal").value(85.2))
                .andExpect(jsonPath("$[0].notas.pagamento").value(0.82))
                .andExpect(jsonPath("$[0].pesos.preco").value(50.0))
                .andExpect(jsonPath("$[0].precoTotal").value(35000.00))
                .andExpect(jsonPath("$[0].empresa.email").doesNotExist())
                .andExpect(jsonPath("$[0].contato").doesNotExist());

        ArgumentCaptor<FiltroPropostas> filtro = ArgumentCaptor.forClass(FiltroPropostas.class);
        verify(comparacaoService).listarPropostas(eq(10L), eq(50L), filtro.capture());
        assertThat(filtro.getValue().ordenarPor()).isEqualTo(OrdenacaoPropostas.PRECO);
    }

    @Test
    @DisplayName("RN-006-06: detalhe sem escolha não mostra os contatos")
    void detalheSemContato() throws Exception {
        when(comparacaoService.detalhar(10L, 50L, 31L))
                .thenReturn(new DetalheProposta(c.alfa(), ranking.getFirst(), false, false));

        mvc.perform(get("/api/cotacoes/50/propostas/31").with(cliente(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contato").value(nullValue()))
                .andExpect(jsonPath("$.posicao").value(1))
                .andExpect(jsonPath("$.observacoes").value(nullValue()));
    }

    @Test
    @DisplayName("CA-006-03: a escolha devolve os contatos da empresa")
    void escolha() throws Exception {
        c.cotacao().setSituacao(SituacaoCotacao.CONCLUIDA);
        when(comparacaoService.escolher(10L, 50L, 32L)).thenReturn(new EscolhaRealizada(c.cotacao(), c.beta(), 3));

        mvc.perform(post("/api/cotacoes/50/escolha").with(cliente(10)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"propostaId": 32}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDA"))
                .andExpect(jsonPath("$.posicaoRanking").value(3))
                .andExpect(jsonPath("$.empresa.nomeFantasia").value("Beta"))
                .andExpect(jsonPath("$.contato.telefone").value("85999990000"));
    }

    @Test
    @DisplayName("Filtro inválido responde 400")
    void filtroInvalido() throws Exception {
        mvc.perform(get("/api/cotacoes/50/propostas").param("prazoMax", "0").with(cliente(10)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("prazoMax"));
    }
}
