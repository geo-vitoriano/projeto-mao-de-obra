package br.com.maodeobra.business.dashboard;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.Fixtures.Cenario;
import br.com.maodeobra.business.comparacao.ComparacaoService;
import br.com.maodeobra.business.indicacao.CalculadoraIndicacao;
import br.com.maodeobra.business.indicacao.PreferenciasIndicacao;
import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.entity.enums.Uf;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.PropostaRepository;
import br.com.maodeobra.repository.projecao.ContagemPropostas;
import br.com.maodeobra.repository.projecao.ResumoCotacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

import static br.com.maodeobra.business.Fixtures.HOJE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Spec 007: dashboards da cotação e administrativo. */
class DashboardServiceTest {

    private final ComparacaoService comparacaoService = mock(ComparacaoService.class);
    private final CotacaoRepository cotacaoRepository = mock(CotacaoRepository.class);
    private final PropostaRepository propostaRepository = mock(PropostaRepository.class);
    private final DashboardService service = new DashboardService(
            comparacaoService, cotacaoRepository, propostaRepository, Fixtures.relogio());

    @Test
    @DisplayName("CA-007-01: indicadores da cotação Alfa, Beta e Gama")
    void indicadoresDaCotacao() {
        Cenario c = Cenario.criar();
        List<ResultadoIndicacao> ranking = new CalculadoraIndicacao().calcular(
                List.of(c.alfa(), c.beta(), c.gama()), PreferenciasIndicacao.de(c.cotacao()), HOJE);
        when(comparacaoService.ranking(10L, 50L)).thenReturn(ranking);

        DashboardCotacao dashboard = service.dashboardCotacao(10L, 50L);

        assertThat(dashboard.disponivel()).isTrue();
        DashboardCotacao.Indicadores i = dashboard.indicadores();
        assertThat(i.menorPreco()).isEqualByComparingTo("30000.00");
        assertThat(i.precoMedio()).isEqualByComparingTo("35000.00");
        assertThat(i.maiorPreco()).isEqualByComparingTo("40000.00");
        assertThat(i.economiaPotencial()).isEqualByComparingTo("5000.00");
        assertThat(i.economiaPercentual()).isEqualByComparingTo("14.3");
        assertThat(i.menorPrazoDias()).isEqualTo(45);
        assertThat(i.maiorPrazoDias()).isEqualTo(60);
        assertThat(dashboard.propostas()).extracting(DashboardCotacao.ItemProposta::empresa)
                .containsExactly("Alfa", "Gama", "Beta");
    }

    @Test
    @DisplayName("CA-007-02: com menos de 2 propostas o comparativo não aparece")
    void indisponivelComUmaProposta() {
        Cenario c = Cenario.criar();
        List<ResultadoIndicacao> ranking = new CalculadoraIndicacao().calcular(
                List.of(c.alfa()), PreferenciasIndicacao.de(c.cotacao()), HOJE);
        when(comparacaoService.ranking(10L, 50L)).thenReturn(ranking);

        DashboardCotacao dashboard = service.dashboardCotacao(10L, 50L);

        assertThat(dashboard.disponivel()).isFalse();
        assertThat(dashboard.mensagem()).isEqualTo("O comparativo aparece a partir de 2 propostas");
        assertThat(dashboard.indicadores()).isNull();
    }

    @Test
    @DisplayName("RF-007-07 a RF-007-10: indicadores administrativos")
    void dashboardAdmin() {
        Instant de = Instant.parse("2026-11-01T03:00:00Z");
        Instant ate = Instant.parse("2027-01-01T03:00:00Z");
        when(cotacaoRepository.resumir(de, ate, null)).thenReturn(List.of(
                resumo(1, SituacaoCotacao.CONCLUIDA, "2026-11-10T15:00:00Z", 1, "Fortaleza", 1),
                resumo(2, SituacaoCotacao.CANCELADA, "2026-11-20T15:00:00Z", 1, "Fortaleza", null),
                resumo(3, SituacaoCotacao.CONCLUIDA, "2026-12-01T15:00:00Z", 2, "Sobral", 3),
                resumo(4, SituacaoCotacao.ABERTA, "2026-12-02T15:00:00Z", 2, "Sobral", null)));
        when(propostaRepository.contarPorCotacao(SituacaoProposta.ATIVA, de, ate)).thenReturn(List.of(
                new ContagemPropostas(1L, 3L), new ContagemPropostas(2L, 1L), new ContagemPropostas(3L, 2L)));

        DashboardAdmin dashboard = service.dashboardAdmin(de, ate, null);

        assertThat(dashboard.totalCotacoes()).isEqualTo(4);
        assertThat(dashboard.totalPorSituacao()).containsEntry(SituacaoCotacao.CONCLUIDA, 2L)
                .containsEntry(SituacaoCotacao.EXPIRADA, 0L);
        assertThat(dashboard.taxaConversao()).isEqualByComparingTo("66.7");
        assertThat(dashboard.posicaoMediaEscolhida()).isEqualByComparingTo("2.00");
        assertThat(dashboard.mediaPropostasPorCotacao()).isEqualByComparingTo("1.5");
        assertThat(dashboard.cotacoesPorMes()).extracting(DashboardAdmin.CotacoesNoMes::mes)
                .containsExactly(YearMonth.of(2026, 11), YearMonth.of(2026, 12));
        assertThat(dashboard.mediaPropostasPorRegiao())
                .extracting(DashboardAdmin.MediaPorRegiao::cidade, r -> r.mediaPropostas().toPlainString())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Fortaleza", "2.0"),
                        org.assertj.core.groups.Tuple.tuple("Sobral", "1.0"));
    }

    @Test
    @DisplayName("Período inválido no dashboard administrativo")
    void periodoInvalido() {
        Instant data = Instant.parse("2026-12-01T00:00:00Z");

        assertThatThrownBy(() -> service.dashboardAdmin(data, data, null))
                .isInstanceOf(DadosInvalidosException.class);
    }

    private static ResumoCotacao resumo(long id, SituacaoCotacao situacao, String criadoEm, long regiaoId,
                                        String cidade, Integer posicao) {
        return new ResumoCotacao(id, situacao, Instant.parse(criadoEm), regiaoId, cidade, Uf.CE, posicao);
    }
}
