package br.com.maodeobra.business.evento;

import java.time.Instant;
import java.util.UUID;

/** A cotação recebeu a primeira proposta: o cliente é avisado (spec 008). */
public record PropostaRegistradaEvento(UUID eventoId, Instant ocorridoEm, Long cotacaoId, Long propostaId, Long clienteId)
        implements EventoDominio {

    public static final String TIPO = "proposta.registrada";

    public PropostaRegistradaEvento(Instant ocorridoEm, Long cotacaoId, Long propostaId, Long clienteId) {
        this(UUID.randomUUID(), ocorridoEm, cotacaoId, propostaId, clienteId);
    }

    @Override
    public String tipo() {
        return TIPO;
    }
}
