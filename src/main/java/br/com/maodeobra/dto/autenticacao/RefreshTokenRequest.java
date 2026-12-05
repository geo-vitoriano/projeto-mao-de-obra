package br.com.maodeobra.dto.autenticacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Renovação do token de acesso e logout (RF-001-03, RF-001-04). */
public record RefreshTokenRequest(
        @NotBlank(message = "Informe o refresh token")
        @Size(max = 200, message = "Refresh token inválido")
        String refreshToken) {

    @Override
    public String toString() {
        return "RefreshTokenRequest[refreshToken=***]";
    }
}
