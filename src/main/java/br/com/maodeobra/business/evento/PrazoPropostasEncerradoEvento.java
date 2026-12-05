package br.com.maodeobra.business.evento;

import java.time.Instant;
import java.util.UUID;

/**
 * O prazo de propostas de uma cotação terminou (spec 008).
 * Com propostas, o cliente é avisado de que já pode escolher; sem propostas, a cotação expirou.
 */
public record PrazoPropostasEncerradoEvento(UUID eventoId, Instant ocorridoEm, Long cotacaoId, Long clienteId,
                                            boolean recebeuPropostas) implements EventoDominio {

    public static final String TIPO = "cotacao.prazo-encerrado";

    public PrazoPropostasEncerradoEvento(Instant ocorridoEm, Long cotacaoId, Long clienteId, boolean recebeuPropostas) {
        this(UUID.randomUUID(), ocorridoEm, cotacaoId, clienteId, recebeuPropostas);
    }

    @Override
    public String tipo() {
        return TIPO;
    }
}
