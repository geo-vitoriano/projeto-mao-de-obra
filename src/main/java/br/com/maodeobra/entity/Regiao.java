package br.com.maodeobra.entity;

import br.com.maodeobra.entity.enums.Uf;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Região de atuação das empresas e local da cotação (spec 002). Única por cidade + UF (RN-002-03). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "regiao", uniqueConstraints = @UniqueConstraint(name = "uk_regiao_cidade_uf", columnNames = {"cidade", "uf"}))
public class Regiao extends EntidadeBase {

    @Column(nullable = false, length = 100)
    private String cidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Uf uf;

    /** Região nunca é apagada, só desativada (RN-002-04). */
    @Column(nullable = false)
    private boolean ativa = true;

    public Regiao(String cidade, Uf uf) {
        this.cidade = cidade;
        this.uf = uf;
    }
}
