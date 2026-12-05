package br.com.maodeobra.business.dashboard;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dashboard de uma cotação para o cliente (RF-007-01 a RF-007-06).
 * A lista de propostas alimenta os três gráficos: barras de preço (material e mão de obra),
 * dispersão preço × prazo e barras de nota final.
 *
 * @param disponivel          false quando há menos de 2 propostas válidas (RN-007-01)
 * @param mensagem            explicação quando não está disponível
 * @param quantidadePropostas propostas válidas da cotação
 * @param indicadores         nulo quando não está disponível
 * @param propostas           em ordem de ranking; vazia quando não está disponível
 */
public record DashboardCotacao(
        boolean disponivel,
        String mensagem,
        int quantidadePropostas,
        Indicadores indicadores,
        List<ItemProposta> propostas) {

    public static final int MINIMO_PROPOSTAS = 2;

    public DashboardCotacao {
        propostas = List.copyOf(propostas);
    }

    static DashboardCotacao indisponivel(int quantidadePropostas) {
        return new DashboardCotacao(false, "O comparativo aparece a partir de " + MINIMO_PROPOSTAS + " propostas",
                quantidadePropostas, null, List.of());
    }

    /**
     * @param economiaPotencial   preço médio − menor preço, em R$ (RF-007-02)
     * @param economiaPercentual  economia sobre o preço médio, em %, com 1 casa decimal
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

    public record ItemProposta(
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
