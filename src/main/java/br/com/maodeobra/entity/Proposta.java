package br.com.maodeobra.entity;

import br.com.maodeobra.entity.enums.SituacaoProposta;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Resposta de uma empresa a uma cotação (spec 004). Guarda os quatro critérios da indicação:
 * preço (material e mão de obra), prazo, forma de pagamento e marcas.
 * <p>
 * "No máximo uma proposta ATIVA por empresa e cotação" (RN-004-02) é garantido por um índice
 * único parcial no PostgreSQL, criado na migração do banco.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "proposta", indexes = {
        @Index(name = "ix_proposta_cotacao_situacao", columnList = "cotacao_id, situacao"),
        @Index(name = "ix_proposta_empresa", columnList = "empresa_id")
})
public class Proposta extends EntidadeBase {

    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cotacao_id", nullable = false)
    private Cotacao cotacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    /** Maior ou igual a 0 (RN-004-04). */
    @Column(name = "preco_material", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoMaterial;

    /** Maior que 0 (RN-004-04). */
    @Column(name = "preco_mao_de_obra", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoMaoDeObra;

    /** De 1 a 1.095 dias (RN-004-05). */
    @Column(name = "prazo_conclusao_dias", nullable = false)
    private int prazoConclusaoDias;

    @Embedded
    private FormaPagamento pagamento;

    /** Marcas dos principais materiais: pelo menos uma (RN-004-07). */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ElementCollection
    @CollectionTable(name = "proposta_marca", joinColumns = @JoinColumn(name = "proposta_id"))
    @Column(name = "marca", nullable = false, length = 80)
    private Set<String> marcas = new HashSet<>();

    /** Data até a qual a proposta vale: mínimo de 7 dias (RN-004-08). */
    @Column(name = "validade_ate", nullable = false)
    private LocalDate validadeAte;

    @Column(length = 1000)
    private String observacoes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoProposta situacao = SituacaoProposta.ATIVA;

    /** Liga a proposta à cotação nos dois lados da relação. */
    public void vincularCotacao(Cotacao cotacao) {
        this.cotacao = cotacao;
        cotacao.adicionarProposta(this);
    }

    /** Preço total = material + mão de obra (RN-004-04). Calculado, não gravado. */
    public BigDecimal getPrecoTotal() {
        return precoMaterial.add(precoMaoDeObra);
    }

    public boolean isVencida(LocalDate hoje) {
        return validadeAte.isBefore(hoje);
    }

    /** Pode entrar no ranking e ser escolhida (RN-005-10, RN-006-03). */
    public boolean isValida(LocalDate hoje) {
        return situacao == SituacaoProposta.ATIVA && !isVencida(hoje);
    }

    public Set<String> getMarcas() {
        return Collections.unmodifiableSet(marcas);
    }

    public void definirMarcas(Set<String> novasMarcas) {
        marcas.clear();
        marcas.addAll(novasMarcas);
    }
}
