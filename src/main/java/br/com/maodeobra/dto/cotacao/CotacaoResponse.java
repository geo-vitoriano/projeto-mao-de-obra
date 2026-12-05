package br.com.maodeobra.dto.cotacao;

import br.com.maodeobra.dto.comum.PesosDto;
import br.com.maodeobra.dto.regiao.RegiaoResponse;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoServico;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Detalhe da cotação (RF-003-05).
 *
 * @param prazoPropostasEncerrado  true quando não entram mais propostas (RN-003-06)
 * @param propostaEscolhidaId      preenchido quando a cotação está CONCLUIDA
 * @param posicaoRankingEscolhida  posição da proposta escolhida no ranking (RN-006-05)
 */
public record CotacaoResponse(
        Long id,
        TipoServico tipoServico,
        TipoImovel tipoImovel,
        RegiaoResponse regiao,
        BigDecimal areaM2,
        String descricao,
        SituacaoCotacao situacao,
        Instant prazoPropostasAte,
        boolean prazoPropostasEncerrado,
        PreferenciasDto preferencias,
        PesosDto pesos,
        Long propostaEscolhidaId,
        Integer posicaoRankingEscolhida,
        Instant escolhidaEm,
        Instant canceladaEm,
        Instant criadoEm) {
}
