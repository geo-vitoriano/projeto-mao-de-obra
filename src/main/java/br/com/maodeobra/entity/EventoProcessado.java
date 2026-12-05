package br.com.maodeobra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Registro dos eventos da fila já processados pelo worker, para que o consumo
 * seja idempotente: um evento repetido é ignorado (RN-008-03).
 * <p>
 * A chave é o próprio eventoId (UUID gerado por quem publica), por isso não estende EntidadeBase.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "evento_processado")
public class EventoProcessado {

    @Id
    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(nullable = false, length = 60)
    private String tipo;

    @Column(name = "processado_em", nullable = false)
    private Instant processadoEm;

    public EventoProcessado(UUID eventoId, String tipo, Instant processadoEm) {
        this.eventoId = eventoId;
        this.tipo = tipo;
        this.processadoEm = processadoEm;
    }
}
