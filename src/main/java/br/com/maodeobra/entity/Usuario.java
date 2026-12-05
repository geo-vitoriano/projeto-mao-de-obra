package br.com.maodeobra.entity;

import br.com.maodeobra.entity.enums.Perfil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Locale;

/** Usuário do sistema: cliente ou admin (spec 001). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "usuario")
public class Usuario extends EntidadeBase {

    @Column(nullable = false, length = 120)
    private String nome;

    /** Único e sem diferença de maiúsculas (RN-001-01): sempre gravado em minúsculas. */
    @Column(nullable = false, unique = true, length = 160)
    private String email;

    /** Hash BCrypt da senha (RN-001-03). A senha em texto nunca é gravada. */
    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil = Perfil.CLIENTE;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Tentativas de login erradas seguidas (RN-001-06). */
    @Column(name = "tentativas_login_falhas", nullable = false)
    private int tentativasLoginFalhas;

    /** Momento da última tentativa errada; define a janela de 15 minutos (RN-001-06). */
    @Column(name = "ultima_falha_login_em")
    private Instant ultimaFalhaLoginEm;

    /** Até quando o login está bloqueado após 5 tentativas erradas (RN-001-06). */
    @Column(name = "bloqueado_ate")
    private Instant bloqueadoAte;

    public void setEmail(String email) {
        this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isBloqueado(Instant agora) {
        return bloqueadoAte != null && bloqueadoAte.isAfter(agora);
    }
}
