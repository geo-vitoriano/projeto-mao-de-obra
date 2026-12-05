package br.com.maodeobra.business.cotacao;

import br.com.maodeobra.entity.PesosCriterios;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoPagamento;
import br.com.maodeobra.entity.enums.TipoServico;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Dados para criar uma cotação (RF-003-01 a RF-003-03).
 *
 * @param prazoPropostasDias      nulo usa o padrão de 7 dias (RN-003-03)
 * @param marcasPreferidas        opcional
 * @param prazoMaximoObraDias     opcional
 * @param formaPagamentoPreferida opcional
 * @param pesos                   nulo usa os pesos padrão (RN-005-01)
 */
public record NovaCotacao(
        TipoServico tipoServico,
        TipoImovel tipoImovel,
        Long regiaoId,
        BigDecimal areaM2,
        String descricao,
        Integer prazoPropostasDias,
        Set<String> marcasPreferidas,
        Integer prazoMaximoObraDias,
        TipoPagamento formaPagamentoPreferida,
        PesosCriterios pesos) {
}
