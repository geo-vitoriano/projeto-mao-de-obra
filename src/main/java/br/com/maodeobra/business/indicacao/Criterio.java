package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.PesosCriterios;

/** Os quatro critérios da regra de indicação (spec 005). */
public enum Criterio {
    PRECO,
    PRAZO,
    PAGAMENTO,
    MARCA;

    /** Peso configurado para este critério, de 0 a 100. */
    public int pesoEm(PesosCriterios pesos) {
        return switch (this) {
            case PRECO -> pesos.getPreco();
            case PRAZO -> pesos.getPrazo();
            case PAGAMENTO -> pesos.getPagamento();
            case MARCA -> pesos.getMarca();
        };
    }
}
