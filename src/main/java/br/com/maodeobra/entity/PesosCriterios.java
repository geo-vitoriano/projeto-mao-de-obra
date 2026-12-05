package br.com.maodeobra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Pesos dos critérios de indicação, de 0 a 100, com soma 100 (RN-005-01 e RN-005-02).
 * Gravados nas colunas peso_* da tabela cotacao.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class PesosCriterios {

    public static final int PRECO_PADRAO = 50;
    public static final int PRAZO_PADRAO = 25;
    public static final int PAGAMENTO_PADRAO = 15;
    public static final int MARCA_PADRAO = 10;

    @Column(name = "peso_preco", nullable = false)
    private int preco;

    @Column(name = "peso_prazo", nullable = false)
    private int prazo;

    @Column(name = "peso_pagamento", nullable = false)
    private int pagamento;

    @Column(name = "peso_marca", nullable = false)
    private int marca;

    public static PesosCriterios padrao() {
        return new PesosCriterios(PRECO_PADRAO, PRAZO_PADRAO, PAGAMENTO_PADRAO, MARCA_PADRAO);
    }

    public int soma() {
        return preco + prazo + pagamento + marca;
    }
}
