package br.com.maodeobra.dto.comum;

import jakarta.validation.constraints.NotNull;

/** Ativa ou desativa um cadastro (RF-002-01, RF-002-04). */
public record SituacaoRequest(
        @NotNull(message = "Informe se o cadastro fica ativo")
        Boolean ativa) {
}
