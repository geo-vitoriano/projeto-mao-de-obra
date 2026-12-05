package br.com.maodeobra.business.evento;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Cliente criou uma cotação: as empresas convidadas são avisadas (spec 008). */
public record CotacaoCriadaEvento(UUID eventoId, Instant ocorridoEm, Long cotacaoId, List<Long> empresaIds)
        implements EventoDominio {

    public static final String TIPO = "cotacao.criada";

    public CotacaoCriadaEvento {
        empresaIds = List.copyOf(empresaIds);
    }

    public CotacaoCriadaEvento(Instant ocorridoEm, Long cotacaoId, List<Long> empresaIds) {
        this(UUID.randomUUID(), ocorridoEm, cotacaoId, empresaIds);
    }

    @Override
    public String tipo() {
        return TIPO;
    }
}
