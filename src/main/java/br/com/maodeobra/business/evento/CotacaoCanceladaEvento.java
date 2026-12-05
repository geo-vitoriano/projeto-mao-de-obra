package br.com.maodeobra.business.evento;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** O cliente cancelou a cotação: as empresas que enviaram proposta são avisadas (spec 008). */
public record CotacaoCanceladaEvento(UUID eventoId, Instant ocorridoEm, Long cotacaoId, List<Long> empresaIdsComProposta)
        implements EventoDominio {

    public static final String TIPO = "cotacao.cancelada";

    public CotacaoCanceladaEvento {
        empresaIdsComProposta = List.copyOf(empresaIdsComProposta);
    }

    public CotacaoCanceladaEvento(Instant ocorridoEm, Long cotacaoId, List<Long> empresaIdsComProposta) {
        this(UUID.randomUUID(), ocorridoEm, cotacaoId, empresaIdsComProposta);
    }

    @Override
    public String tipo() {
        return TIPO;
    }
}
