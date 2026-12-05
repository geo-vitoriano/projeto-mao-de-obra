package br.com.maodeobra.dto.usuario;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Alteração dos dados do próprio usuário (RF-001-06). Campos nulos não mudam.
 * Para trocar a senha, informe a senha atual e a nova.
 */
public record AtualizarUsuarioRequest(
        @Size(min = 1, max = 120, message = "O nome deve ter de 1 a 120 caracteres")
        String nome,

        @Size(max = 72, message = "A senha deve ter até 72 caracteres")
        String senhaAtual,

        @Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).{8,72}$",
                message = "A senha deve ter de 8 a 72 caracteres, com pelo menos uma letra e um número")
        String novaSenha) {

    @AssertTrue(message = "Informe a senha atual para trocar a senha")
    public boolean isSenhaAtualInformada() {
        return novaSenha == null || (senhaAtual != null && !senhaAtual.isBlank());
    }

    @Override
    public String toString() {
        return "AtualizarUsuarioRequest[nome=" + nome + ", senhas=***]";
    }
}
