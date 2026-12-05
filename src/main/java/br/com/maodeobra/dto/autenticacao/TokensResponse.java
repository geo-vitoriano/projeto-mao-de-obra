package br.com.maodeobra.dto.autenticacao;

import java.time.Instant;

/**
 * Tokens entregues no login e na renovação (RF-001-02, RF-001-03).
 * O access token vai no cabeçalho {@code Authorization: Bearer <accessToken>}.
 */
public record TokensResponse(
        String accessToken,
        String tipo,
        Instant accessTokenExpiraEm,
        String refreshToken,
        Instant refreshTokenExpiraEm) {

    public static final String TIPO_BEARER = "Bearer";

    @Override
    public String toString() {
        return "TokensResponse[tipo=" + tipo + ", accessTokenExpiraEm=" + accessTokenExpiraEm
                + ", refreshTokenExpiraEm=" + refreshTokenExpiraEm + ", tokens=***]";
    }
}
