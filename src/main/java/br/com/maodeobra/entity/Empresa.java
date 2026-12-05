package br.com.maodeobra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Empresa de construção ou reforma (spec 002). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "empresa")
public class Empresa extends EntidadeBase {

    @Column(name = "razao_social", nullable = false, length = 150)
    private String razaoSocial;

    @Column(name = "nome_fantasia", nullable = false, length = 150)
    private String nomeFantasia;

    /** Só os 14 dígitos, sem pontuação; único (RN-002-01). */
    @Column(nullable = false, unique = true, length = 14)
    private String cnpj;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(nullable = false, length = 20)
    private String telefone;

    /** Empresa nunca é apagada, só desativada (RN-002-04, RN-002-05). */
    @Column(nullable = false)
    private boolean ativa = true;

    /** Regiões onde a empresa atua: pelo menos uma (RN-002-02). */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @ManyToMany
    @JoinTable(
            name = "empresa_regiao",
            joinColumns = @JoinColumn(name = "empresa_id"),
            inverseJoinColumns = @JoinColumn(name = "regiao_id"))
    private Set<Regiao> regioes = new HashSet<>();

    public Set<Regiao> getRegioes() {
        return Collections.unmodifiableSet(regioes);
    }

    public void adicionarRegiao(Regiao regiao) {
        regioes.add(regiao);
    }

    public void removerRegiao(Regiao regiao) {
        regioes.remove(regiao);
    }

    public void substituirRegioes(Set<Regiao> novasRegioes) {
        regioes.clear();
        regioes.addAll(novasRegioes);
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj == null ? null : cnpj.replaceAll("\\D", "");
    }
}
