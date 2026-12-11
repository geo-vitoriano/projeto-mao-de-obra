package br.com.maodeobra.controller;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.Fixtures.Cenario;
import br.com.maodeobra.business.comparacao.ComparacaoService;
import br.com.maodeobra.business.comparacao.EscolhaRealizada;
import br.com.maodeobra.business.cotacao.CotacaoService;
import br.com.maodeobra.business.indicacao.CalculadoraIndicacao;
import br.com.maodeobra.business.indicacao.PreferenciasIndicacao;
import br.com.maodeobra.business.proposta.PropostaService;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static br.com.maodeobra.controller.ConfigTesteWeb.admin;
import static br.com.maodeobra.controller.ConfigTesteWeb.cliente;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RF-006-08 pela API: o ADMIN vê o ranking e conclui a cotação em nome do cliente. */
@WebMvcTest(AdminCotacaoController.class)
@Import(ConfigTesteWeb.class)
@TestPropertySource(properties = ConfigTesteWeb.SEGREDO)
class AdminCotacaoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CotacaoService cotacaoService;

    @MockitoBean
    private PropostaService propostaService;

    @MockitoBean
    private ComparacaoService comparacaoService;

    @Test
    @DisplayName("RF-006-08: ranking da cotação para o admin, com a recomendada em 1º")
    void ranking() throws Exception {
        Cenario c = Cenario.criar();
        when(comparacaoService.rankingAdmin(50L)).thenReturn(new CalculadoraIndicacao().calcular(
                List.of(c.alfa(), c.beta(), c.gama()), PreferenciasIndicacao.de(c.cotacao()), Fixtures.HOJE));

        mvc.perform(get("/api/admin/cotacoes/50/ranking").with(admin(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].empresa.nomeFantasia").value("Alfa"))
                .andExpect(jsonPath("$[0].posicao").value(1))
                .andExpect(jsonPath("$[0].recomendada").value(true))
                .andExpect(jsonPath("$[0].notas.preco").exists())
                .andExpect(jsonPath("$[0].pesos.preco").value(50.0))
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    @DisplayName("RF-006-08: o admin conclui a cotação com a proposta escolhida")
    void escolha() throws Exception {
        Cenario c = Cenario.criar();
        c.cotacao().setSituacao(SituacaoCotacao.CONCLUIDA);
        when(comparacaoService.escolherComoAdmin(50L, 33L)).thenReturn(new EscolhaRealizada(c.cotacao(), c.gama(), 2));

        mvc.perform(post("/api/admin/cotacoes/50/escolha").with(admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"propostaId": 33}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDA"))
                .andExpect(jsonPath("$.posicaoRanking").value(2))
                .andExpect(jsonPath("$.empresa.nomeFantasia").value("Gama"));
    }

    @Test
    @DisplayName("Regra de negócio violada responde 422 com a mensagem")
    void cotacaoFinalizada() throws Exception {
        when(comparacaoService.escolherComoAdmin(50L, 31L)).thenThrow(new RegraNegocioException("Cotação já finalizada"));

        mvc.perform(post("/api/admin/cotacoes/50/escolha").with(admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"propostaId": 31}"""))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.detail").value("Cotação já finalizada"));
    }

    @Test
    @DisplayName("Sem propostaId responde 400")
    void semProposta() throws Exception {
        mvc.perform(post("/api/admin/cotacoes/50/escolha").with(admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verify(comparacaoService, never()).escolherComoAdmin(anyLong(), any());
    }

    @Test
    @DisplayName("Admin cria uma nova cotação diretamente pelo painel")
    void criarCotacao() throws Exception {
        Cenario c = Cenario.criar();
        when(cotacaoService.criar(anyLong(), any())).thenReturn(c.cotacao());

        mvc.perform(post("/api/admin/cotacoes").with(admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoServico": "REFORMA",
                                  "tipoImovel": "ESCRITORIO",
                                  "regiaoId": 1,
                                  "areaM2": 85.0,
                                  "descricao": "Reforma completa do escritório com pintura, elétrica e piso.",
                                  "prazoPropostasDias": 7
                                }"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50));
        verify(cotacaoService).criar(anyLong(), any());
    }

    @Test
    @DisplayName("Cliente não acessa o ranking, a criação nem a escolha do admin")
    void clienteNaoAcessa() throws Exception {
        mvc.perform(get("/api/admin/cotacoes/50/ranking").with(cliente(10)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/cotacoes").with(cliente(10)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoServico": "REFORMA",
                                  "tipoImovel": "CASA",
                                  "regiaoId": 1,
                                  "areaM2": 85.0,
                                  "descricao": "Reforma completa do escritório com pintura, elétrica e piso."
                                }"""))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/cotacoes/50/escolha").with(cliente(10)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"propostaId": 31}"""))
                .andExpect(status().isForbidden());
        verify(cotacaoService, never()).criar(anyLong(), any());
        verify(comparacaoService, never()).escolherComoAdmin(anyLong(), any());
    }
}
