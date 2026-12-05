package br.com.maodeobra.business.evento;

import java.time.Instant;
import java.util.UUID;

/** O cliente escolheu uma proposta: a empresa é avisada e o dashboard é atualizado (spec 008). */
public record PropostaEscolhidaEvento(UUID eventoId, Instant ocorridoEm, Long cotacaoId, Long propostaId,
                                      Long empresaId, int posicaoRanking) implements EventoDominio {

    public static final String TIPO = "proposta.escolhida";

    public PropostaEscolhidaEvento(Instant ocorridoEm, Long cotacaoId, Long propostaId, Long empresaId, int posicaoRanking) {
        this(UUID.randomUUID(), ocorridoEm, cotacaoId, propostaId, empresaId, posicaoRanking);
    }

    @Override
    public String tipo() {
        return TIPO;
    }
}
