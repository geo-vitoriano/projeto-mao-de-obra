package br.com.maodeobra.dto.dashboard;

import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.Uf;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Indicadores administrativos (RF-007-07 a RF-007-10), sem dados pessoais (RN-007-04).
 *
 * @param geradoEm              quando os números foram calculados (RN-007-03)
 * @param taxaConversao         concluídas ÷ finalizadas, em %; nulo sem cotações finalizadas
 * @param posicaoMediaEscolhida posição média da proposta escolhida no ranking; nulo sem escolhas
 */
public record DashboardAdminResponse(
        Instant de,
        Instant ate,
        Instant geradoEm,
        long totalCotacoes,
        Map<SituacaoCotacao, Long> totalPorSituacao,
        List<CotacoesNoMes> cotacoesPorMes,
        BigDecimal mediaPropostasPorCotacao,
        List<MediaPorRegiao> mediaPropostasPorRegiao,
        BigDecimal taxaConversao,
        BigDecimal posicaoMediaEscolhida) {

    public DashboardAdminResponse {
        totalPorSituacao = Map.copyOf(totalPorSituacao);
        cotacoesPorMes = List.copyOf(cotacoesPorMes);
        mediaPropostasPorRegiao = List.copyOf(mediaPropostasPorRegiao);
    }

    /** @param mes no formato aaaa-mm, por exemplo "2026-11" */
    public record CotacoesNoMes(String mes, Map<SituacaoCotacao, Long> porSituacao) {

        public CotacoesNoMes {
            porSituacao = Map.copyOf(porSituacao);
        }
    }

    public record MediaPorRegiao(Long regiaoId, String cidade, Uf uf, long cotacoes, BigDecimal mediaPropostas) {
    }
}
