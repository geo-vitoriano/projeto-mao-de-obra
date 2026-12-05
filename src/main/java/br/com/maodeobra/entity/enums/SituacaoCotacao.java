package br.com.maodeobra.entity.enums;

/**
 * Ciclo de vida da cotação (RN-003-05): ABERTA → CONCLUIDA, CANCELADA ou EXPIRADA.
 * As três últimas são finais.
 */
public enum SituacaoCotacao {
    ABERTA,
    CONCLUIDA,
    CANCELADA,
    EXPIRADA;

    public boolean isFinal() {
        return this != ABERTA;
    }
}
