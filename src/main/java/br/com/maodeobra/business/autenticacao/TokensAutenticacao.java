package br.com.maodeobra.business.autenticacao;

import java.time.Instant;

/** Tokens entregues no login e na renovação (RF-001-02, RF-001-03). */
public record TokensAutenticacao(
        String accessToken,
        Instant accessTokenExpiraEm,
        String refreshToken,
        Instant refreshTokenExpiraEm) {
}
