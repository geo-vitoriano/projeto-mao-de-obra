package br.com.maodeobra.dto.autenticacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Login por e-mail e senha (RF-001-02). */
public record LoginRequest(
        @NotBlank(message = "Informe o e-mail")
        @Size(max = 160, message = "O e-mail deve ter até 160 caracteres")
        String email,

        @NotBlank(message = "Informe a senha")
        @Size(max = 72, message = "A senha deve ter até 72 caracteres")
        String senha) {

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", senha=***]";
    }
}
