package br.com.maodeobra.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Relógio da aplicação, no fuso do Brasil.
 * <p>
 * A VPS roda em UTC; sem um fuso fixo, "hoje" mudaria às 21h no horário de Brasília e
 * uma proposta poderia vencer 3 horas antes (RN-004-08). Os serviços recebem o {@link Clock}
 * por injeção, o que também permite fixar a data nos testes.
 */
@Configuration(proxyBeanMethods = false)
public class TempoConfig {

    @Bean
    Clock clock(@Value("${app.fuso-horario:America/Sao_Paulo}") String fusoHorario) {
        return Clock.system(ZoneId.of(fusoHorario));
    }
}
