package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Proposta;

import java.math.MathContext;

/** RN-005-04: nota = menor preço total entre as propostas ÷ preço total da proposta. */
public class CriterioPreco implements CriterioIndicacao {

    @Override
    public Criterio criterio() {
        return Criterio.PRECO;
    }

    @Override
    public double nota(Proposta proposta, ContextoIndicacao contexto) {
        return contexto.menorPrecoTotal()
                .divide(proposta.getPrecoTotal(), MathContext.DECIMAL64)
                .doubleValue();
    }
}
