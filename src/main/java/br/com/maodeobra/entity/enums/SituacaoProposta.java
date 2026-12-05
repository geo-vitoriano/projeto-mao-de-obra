package br.com.maodeobra.entity.enums;

/**
 * Situação da proposta (RN-004-02).
 * <ul>
 *   <li>ATIVA: proposta vigente da empresa na cotação (no máximo uma por empresa).</li>
 *   <li>SUBSTITUIDA: trocada por uma proposta mais nova da mesma empresa; fica no histórico.</li>
 *   <li>RETIRADA: removida pelo admin; fica no histórico.</li>
 * </ul>
 * "Vencida" não é situação gravada: é calculada pela data de validade.
 */
public enum SituacaoProposta {
    ATIVA,
    SUBSTITUIDA,
    RETIRADA
}
