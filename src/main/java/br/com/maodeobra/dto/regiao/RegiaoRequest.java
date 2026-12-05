package br.com.maodeobra.dto.regiao;

import br.com.maodeobra.entity.enums.Uf;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro e alteração de região (RF-002-01, RN-002-03). */
public record RegiaoRequest(
        @NotBlank(message = "Informe a cidade")
        @Size(max = 100, message = "A cidade deve ter até 100 caracteres")
        String cidade,

        @NotNull(message = "Informe a UF")
        Uf uf) {
}
