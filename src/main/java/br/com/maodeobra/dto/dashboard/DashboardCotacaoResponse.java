package br.com.maodeobra.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dashboard de uma cotação (RF-007-01 a RF-007-06). A lista de propostas alimenta os três gráficos:
 * barras empilhadas de preço (material e mão de obra), dispersão preço × prazo e barras de nota final.
 *
 * @param disponivel  false com menos de 2 propostas válidas (RN-007-01, CA-007-02)
 * @param mensagem    explicação quando não está disponível
 * @param indicadores nulo quando não está disponível
 */
public record DashboardCotacaoResponse(
        boolean disponivel,
        String mensagem,
        int quantidadePropostas,
        Indicadores indicadores,
        List<Item> propostas) {

    public DashboardCotacaoResponse {
        propostas = List.copyOf(propostas);
    }

    /**
     * @param economiaPotencial  preço médio − menor preço, em R$ (RF-007-02)
     * @param economiaPercentual economia sobre o preço médio, em %
     */
    public record Indicadores(
            BigDecimal menorPreco,
            BigDecimal precoMedio,
            BigDecimal maiorPreco,
            int menorPrazoDias,
            int maiorPrazoDias,
            BigDecimal economiaPotencial,
            BigDecimal economiaPercentual) {
    }

    public record Item(
            Long propostaId,
            String empresa,
            int posicao,
            boolean recomendada,
            BigDecimal precoMaterial,
            BigDecimal precoMaoDeObra,
            BigDecimal precoTotal,
            int prazoDias,
            BigDecimal notaFinal) {
    }
}
