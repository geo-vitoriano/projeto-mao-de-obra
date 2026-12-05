package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Proposta;

/** Um critério da regra de indicação: dá a uma proposta uma nota de 0 a 1. */
public interface CriterioIndicacao {

    Criterio criterio();

    /** Nota da proposta neste critério, de 0 (pior) a 1 (melhor). */
    double nota(Proposta proposta, ContextoIndicacao contexto);
}
