package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.FormaPagamento;
import br.com.maodeobra.entity.Proposta;

/**
 * RN-005-06: quanto menor a entrada e mais parcelas (até 12), melhor para o cliente.
 * <pre>
 * nota = 0,4 × (1 − entrada% ÷ 100) + 0,6 × (min(parcelas, 12) ÷ 12)
 * com juros: nota × 0,8
 * forma de pagamento preferida pelo cliente: nota + 0,1 (máximo 1)
 * </pre>
 */
public class CriterioPagamento implements CriterioIndicacao {

    static final double PESO_ENTRADA = 0.4;
    static final double PESO_PARCELAS = 0.6;
    static final int PARCELAS_REFERENCIA = 12;
    static final double FATOR_JUROS = 0.8;
    static final double BONUS_PREFERENCIA = 0.1;

    @Override
    public Criterio criterio() {
        return Criterio.PAGAMENTO;
    }

    @Override
    public double nota(Proposta proposta, ContextoIndicacao contexto) {
        FormaPagamento pagamento = proposta.getPagamento();

        double entrada = PESO_ENTRADA * (1 - pagamento.getPercentualEntrada() / 100.0);
        double parcelas = PESO_PARCELAS
                * Math.min(pagamento.getNumeroParcelas(), PARCELAS_REFERENCIA) / PARCELAS_REFERENCIA;
        double nota = entrada + parcelas;

        if (pagamento.isComJuros()) {
            nota *= FATOR_JUROS;
        }
        if (pagamento.getTipo() == contexto.preferencias().formaPagamentoPreferida()) {
            nota += BONUS_PREFERENCIA;
        }
        return Math.min(nota, 1.0);
    }
}
