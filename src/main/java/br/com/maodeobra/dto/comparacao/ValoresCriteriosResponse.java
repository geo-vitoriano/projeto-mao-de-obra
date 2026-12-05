package br.com.maodeobra.dto.comparacao;

import java.math.BigDecimal;

/**
 * Um valor para cada critério da indicação. Usado para as notas (0 a 1, 3 casas)
 * e para os pesos efetivos (0 a 100, 1 casa) — spec 005, contrato da API.
 */
public record ValoresCriteriosResponse(
        BigDecimal preco,
        BigDecimal prazo,
        BigDecimal pagamento,
        BigDecimal marca) {
}
