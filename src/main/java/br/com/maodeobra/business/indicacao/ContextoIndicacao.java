package br.com.maodeobra.business.indicacao;

import java.math.BigDecimal;

/**
 * Valores de referência calculados sobre as propostas válidas da cotação,
 * usados pelos critérios que comparam uma proposta com as demais.
 *
 * @param menorPrecoTotal menor preço total entre as propostas válidas (RN-005-04)
 * @param menorPrazoDias  menor prazo de conclusão entre as propostas válidas (RN-005-05)
 * @param preferencias    pesos e preferências do cliente
 */
public record ContextoIndicacao(
        BigDecimal menorPrecoTotal,
        int menorPrazoDias,
        PreferenciasIndicacao preferencias) {
}
