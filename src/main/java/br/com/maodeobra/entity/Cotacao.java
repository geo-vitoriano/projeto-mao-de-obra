package br.com.maodeobra.entity;

import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoPagamento;
import br.com.maodeobra.entity.enums.TipoServico;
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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pedido de cotação feito pelo cliente (spec 003), com as preferências e os pesos
 * da regra de indicação (spec 005) e a escolha final (spec 006).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cotacao", indexes = {
        @Index(name = "ix_cotacao_cliente_situacao", columnList = "cliente_id, situacao"),
        @Index(name = "ix_cotacao_situacao_prazo", columnList = "situacao, prazo_propostas_ate")
})
public class Cotacao extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "regiao_id", nullable = false)
    private Regiao regiao;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_servico", nullable = false, length = 20)
    private TipoServico tipoServico;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_imovel", nullable = false, length = 20)
    private TipoImovel tipoImovel;

    /** Área aproximada em m², maior que 0 e até 10.000 (RN-003-02). */
    @Column(name = "area_m2", nullable = false, precision = 9, scale = 2)
    private BigDecimal areaM2;

    @Column(nullable = false, length = 2000)
    private String descricao;

    /** Fim do prazo para receber propostas: de 3 a 30 dias após a criação (RN-003-03). */
    @Column(name = "prazo_propostas_ate", nullable = false)
    private Instant prazoPropostasAte;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoCotacao situacao = SituacaoCotacao.ABERTA;

    // ---- Preferências do cliente (RF-003-02) ----

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ElementCollection
    @CollectionTable(name = "cotacao_marca_preferida", joinColumns = @JoinColumn(name = "cotacao_id"))
    @Column(name = "marca", nullable = false, length = 80)
    private Set<String> marcasPreferidas = new HashSet<>();

    @Column(name = "prazo_maximo_obra_dias")
    private Integer prazoMaximoObraDias;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento_preferida", length = 30)
    private TipoPagamento formaPagamentoPreferida;

    /** Pesos da regra de indicação; começam com os valores padrão (RN-005-01). */
    @Embedded
    private PesosCriterios pesos = PesosCriterios.padrao();

    // ---- Participantes e propostas ----

    /** Empresas ativas da região no momento da criação (RF-003-04, RN-004-01). */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ManyToMany
    @JoinTable(
            name = "cotacao_empresa",
            joinColumns = @JoinColumn(name = "cotacao_id"),
            inverseJoinColumns = @JoinColumn(name = "empresa_id"))
    private Set<Empresa> empresasConvidadas = new HashSet<>();

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "cotacao")
    private List<Proposta> propostas = new ArrayList<>();

    // ---- Escolha (spec 006) ----

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proposta_escolhida_id")
    private Proposta propostaEscolhida;

    /** Posição da proposta escolhida no ranking, usada nos dashboards (RN-006-05). */
    @Column(name = "posicao_ranking_escolhida")
    private Integer posicaoRankingEscolhida;

    @Column(name = "escolhida_em")
    private Instant escolhidaEm;

    @Column(name = "cancelada_em")
    private Instant canceladaEm;

    /** Quando a rotina de fim de prazo tratou esta cotação; evita processá-la duas vezes (RF-003-07). */
    @Column(name = "prazo_encerrado_processado_em")
    private Instant prazoEncerradoProcessadoEm;

    /** Controle de concorrência otimista: impede duas escolhas simultâneas (RN-006-04). */
    @Version
    @Column(nullable = false)
    private Long versao;

    public Set<String> getMarcasPreferidas() {
        return Collections.unmodifiableSet(marcasPreferidas);
    }

    public void definirMarcasPreferidas(Set<String> marcas) {
        marcasPreferidas.clear();
        marcasPreferidas.addAll(marcas);
    }

    public Set<Empresa> getEmpresasConvidadas() {
        return Collections.unmodifiableSet(empresasConvidadas);
    }

    public void convidarEmpresas(Set<Empresa> empresas) {
        empresasConvidadas.addAll(empresas);
    }

    public boolean isEmpresaConvidada(Empresa empresa) {
        return empresasConvidadas.contains(empresa);
    }

    public List<Proposta> getPropostas() {
        return Collections.unmodifiableList(propostas);
    }

    void adicionarProposta(Proposta proposta) {
        propostas.add(proposta);
    }

    public boolean isPrazoPropostasEncerrado(Instant agora) {
        return !prazoPropostasAte.isAfter(agora);
    }
}
