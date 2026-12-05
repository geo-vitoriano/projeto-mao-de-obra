package br.com.maodeobra.business.evento;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento de domínio publicado pelos serviços (spec 008, RN-008-01).
 * <p>
 * Os serviços publicam com o {@code ApplicationEventPublisher} do Spring, dentro da transação.
 * A camada de mensageria deve escutá-los com {@code @TransactionalEventListener(phase = AFTER_COMMIT)}
 * e repassá-los ao RabbitMQ, para que nenhum evento saia antes de os dados estarem gravados (RN-008-02).
 */
public interface EventoDominio {

    UUID eventoId();

    Instant ocorridoEm();

    /** Nome do evento e chave de roteamento no RabbitMQ, por exemplo "cotacao.criada". */
    String tipo();
}
