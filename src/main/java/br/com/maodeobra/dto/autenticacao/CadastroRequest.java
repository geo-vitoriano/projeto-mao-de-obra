package br.com.maodeobra.dto.autenticacao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cadastro de usuário (RF-001-01). Usado no cadastro público de clientes
 * e na criação de admins por outro admin (RN-001-05).
 */
public record CadastroRequest(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "O nome deve ter até 120 caracteres")
        String nome,

        @NotBlank(message = "Informe o e-mail")
        @Email(message = "E-mail inválido")
        @Size(max = 160, message = "O e-mail deve ter até 160 caracteres")
        String email,

        /** RN-001-02. O limite de 72 é o máximo que o BCrypt considera. */
        @NotBlank(message = "Informe a senha")
        @Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).{8,72}$",
                message = "A senha deve ter de 8 a 72 caracteres, com pelo menos uma letra e um número")
        String senha) {

    @Override
    public String toString() {
        return "CadastroRequest[nome=" + nome + ", email=" + email + ", senha=***]";
    }
}
