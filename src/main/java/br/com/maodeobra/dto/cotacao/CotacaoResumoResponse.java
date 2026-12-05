package br.com.maodeobra.dto.cotacao;

import br.com.maodeobra.dto.regiao.RegiaoResponse;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoServico;

import java.time.Instant;

/** Linha da lista de cotações (RF-003-05). */
public record CotacaoResumoResponse(
        Long id,
        TipoServico tipoServico,
        TipoImovel tipoImovel,
        RegiaoResponse regiao,
        SituacaoCotacao situacao,
        Instant prazoPropostasAte,
        Instant criadoEm) {
}
