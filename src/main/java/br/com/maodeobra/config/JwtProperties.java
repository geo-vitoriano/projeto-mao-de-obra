package br.com.maodeobra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Configuração dos tokens JWT (spec 001), lida das propriedades {@code app.seguranca.jwt.*}.
 *
 * @param segredo               chave HMAC-SHA256 com pelo menos 32 bytes; vem da variável de ambiente JWT_SEGREDO
 * @param emissor               valor do claim "iss", conferido na validação do token
 * @param validadeAccessToken   validade do token de acesso (RN-001-04: 15 minutos)
 * @param validadeRefreshToken  validade do refresh token (RN-001-04: 7 dias)
 */
@ConfigurationProperties(prefix = "app.seguranca.jwt")
public record JwtProperties(
        String segredo,
        @DefaultValue("mao-de-obra") String emissor,
        @DefaultValue("15m") Duration validadeAccessToken,
        @DefaultValue("7d") Duration validadeRefreshToken) {

    static final int TAMANHO_MINIMO_SEGREDO = 32;

    public JwtProperties {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < TAMANHO_MINIMO_SEGREDO) {
            throw new IllegalStateException(
                    "Defina a variável de ambiente JWT_SEGREDO com pelo menos " + TAMANHO_MINIMO_SEGREDO + " caracteres");
        }
    }

    public byte[] segredoEmBytes() {
        return segredo.getBytes(StandardCharsets.UTF_8);
    }
}
