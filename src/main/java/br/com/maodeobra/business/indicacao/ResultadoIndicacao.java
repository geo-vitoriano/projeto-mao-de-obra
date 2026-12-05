package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Proposta;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Uma linha do ranking (RF-005-01 a RF-005-04).
 *
 * @param proposta      proposta avaliada
 * @param posicao       posição no ranking, a partir de 1
 * @param recomendada   true para as até 3 primeiras (RF-005-03)
 * @param notaFinal     nota de 0 a 100, com 1 casa decimal (RN-005-08)
 * @param notas         nota de cada critério, de 0 a 1, com 3 casas decimais
 * @param pesosEfetivos pesos usados no cálculo, já com a redistribuição da marca (RN-005-03), com 1 casa decimal
 */
public record ResultadoIndicacao(
        Proposta proposta,
        int posicao,
        boolean recomendada,
        BigDecimal notaFinal,
        Map<Criterio, BigDecimal> notas,
        Map<Criterio, BigDecimal> pesosEfetivos) {

    public ResultadoIndicacao {
        notas = Map.copyOf(notas);
        pesosEfetivos = Map.copyOf(pesosEfetivos);
    }
}
