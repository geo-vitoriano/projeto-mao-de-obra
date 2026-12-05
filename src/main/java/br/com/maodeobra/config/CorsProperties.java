package br.com.maodeobra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * Origens que podem chamar a API de outro endereço, lidas de {@code app.cors.origens-permitidas}.
 * <p>
 * Em produção o Nginx serve o Vue e a API no mesmo endereço, então a lista fica vazia.
 * Em desenvolvimento, informe o endereço do servidor do Vue (por exemplo, http://localhost:5173).
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(@DefaultValue List<String> origensPermitidas) {
}
