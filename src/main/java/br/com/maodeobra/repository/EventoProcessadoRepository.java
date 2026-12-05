package br.com.maodeobra.repository;

import br.com.maodeobra.entity.EventoProcessado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/** Eventos da fila já processados pelo worker (RN-008-03). */
public interface EventoProcessadoRepository extends JpaRepository<EventoProcessado, UUID> {
}
