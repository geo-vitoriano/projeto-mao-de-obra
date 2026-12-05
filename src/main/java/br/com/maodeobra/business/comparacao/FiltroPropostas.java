package br.com.maodeobra.business.comparacao;

import java.math.BigDecimal;

/**
 * Filtros e ordenação da lista de propostas (RF-006-02, RF-006-03). Campos nulos não filtram.
 *
 * @param precoMaximo preço total máximo
 * @param prazoMaximo prazo de conclusão máximo, em dias
 * @param marca       marca que a proposta deve usar (sem diferença de maiúsculas)
 * @param ordenarPor  nulo mantém a ordem do ranking
 */
public record FiltroPropostas(BigDecimal precoMaximo, Integer prazoMaximo, String marca, OrdenacaoPropostas ordenarPor) {

    public static FiltroPropostas semFiltro() {
        return new FiltroPropostas(null, null, null, OrdenacaoPropostas.RANKING);
    }
}
