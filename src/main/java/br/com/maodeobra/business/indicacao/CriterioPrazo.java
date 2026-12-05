package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Proposta;

/**
 * RN-005-05: nota = menor prazo entre as propostas ÷ prazo da proposta.
 * Se o cliente informou prazo máximo e a proposta passa dele, a nota é multiplicada por 0,5.
 */
public class CriterioPrazo implements CriterioIndicacao {

    static final double PENALIDADE_PRAZO_MAXIMO = 0.5;

    @Override
    public Criterio criterio() {
        return Criterio.PRAZO;
    }

    @Override
    public double nota(Proposta proposta, ContextoIndicacao contexto) {
        int prazo = proposta.getPrazoConclusaoDias();
        if (prazo <= 0) {
            throw new IllegalArgumentException("Prazo de conclusão deve ser maior que zero");
        }
        double nota = (double) contexto.menorPrazoDias() / prazo;

        Integer prazoMaximo = contexto.preferencias().prazoMaximoObraDias();
        if (prazoMaximo != null && prazo > prazoMaximo) {
            nota *= PENALIDADE_PRAZO_MAXIMO;
        }
        return nota;
    }
}
