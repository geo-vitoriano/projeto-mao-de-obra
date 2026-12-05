package br.com.maodeobra.mapper;

import br.com.maodeobra.business.dashboard.DashboardAdmin;
import br.com.maodeobra.business.dashboard.DashboardCotacao;
import br.com.maodeobra.dto.dashboard.DashboardAdminResponse;
import br.com.maodeobra.dto.dashboard.DashboardCotacaoResponse;
import br.com.maodeobra.dto.dashboard.FiltroDashboardAdminRequest;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/** Dashboards (spec 007). */
@Component
public class DashboardMapper {

    private final Clock clock;

    public DashboardMapper(Clock clock) {
        this.clock = clock;
    }

    /** Início do período: 00:00 da data inicial, no fuso da aplicação. */
    public Instant inicio(FiltroDashboardAdminRequest filtro) {
        return filtro.de().atStartOfDay(clock.getZone()).toInstant();
    }

    /** Fim do período (exclusivo): 00:00 do dia seguinte à data final, para incluir o último dia inteiro. */
    public Instant fim(FiltroDashboardAdminRequest filtro) {
        return filtro.ate().plusDays(1).atStartOfDay(clock.getZone()).toInstant();
    }

    public DashboardCotacaoResponse toResponse(DashboardCotacao dashboard) {
        DashboardCotacao.Indicadores i = dashboard.indicadores();
        DashboardCotacaoResponse.Indicadores indicadores = i == null ? null : new DashboardCotacaoResponse.Indicadores(
                i.menorPreco(), i.precoMedio(), i.maiorPreco(), i.menorPrazoDias(), i.maiorPrazoDias(),
                i.economiaPotencial(), i.economiaPercentual());
        return new DashboardCotacaoResponse(
                dashboard.disponivel(),
                dashboard.mensagem(),
                dashboard.quantidadePropostas(),
                indicadores,
                dashboard.propostas().stream()
                        .map(p -> new DashboardCotacaoResponse.Item(
                                p.propostaId(), p.empresa(), p.posicao(), p.recomendada(), p.precoMaterial(),
                                p.precoMaoDeObra(), p.precoTotal(), p.prazoDias(), p.notaFinal()))
                        .toList());
    }

    public DashboardAdminResponse toResponse(DashboardAdmin dashboard) {
        return new DashboardAdminResponse(
                dashboard.de(),
                dashboard.ate(),
                dashboard.geradoEm(),
                dashboard.totalCotacoes(),
                dashboard.totalPorSituacao(),
                dashboard.cotacoesPorMes().stream()
                        .map(m -> new DashboardAdminResponse.CotacoesNoMes(m.mes().toString(), m.porSituacao()))
                        .toList(),
                dashboard.mediaPropostasPorCotacao(),
                dashboard.mediaPropostasPorRegiao().stream()
                        .map(r -> new DashboardAdminResponse.MediaPorRegiao(
                                r.regiaoId(), r.cidade(), r.uf(), r.cotacoes(), r.mediaPropostas()))
                        .toList(),
                dashboard.taxaConversao(),
                dashboard.posicaoMediaEscolhida());
    }
}
