package br.com.maodeobra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Token de renovação do login (RF-001-03 e RF-001-04).
 * Guarda só o hash SHA-256 do token, nunca o valor original.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "refresh_token", indexes = @Index(name = "ix_refresh_token_usuario", columnList = "usuario_id"))
public class RefreshToken extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /** Validade de 7 dias (RN-001-04). */
    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    /** Preenchido no logout ou quando o token é trocado por um novo. */
    @Column(name = "revogado_em")
    private Instant revogadoEm;

    public boolean isValido(Instant agora) {
        return revogadoEm == null && expiraEm.isAfter(agora);
    }
}
