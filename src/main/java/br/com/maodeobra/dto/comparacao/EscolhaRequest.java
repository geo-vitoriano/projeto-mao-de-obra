package br.com.maodeobra.dto.comparacao;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Escolha da proposta pelo cliente (RF-006-06). */
public record EscolhaRequest(
        @NotNull(message = "Informe a proposta escolhida")
        @Positive(message = "Proposta inválida")
        Long propostaId) {
}
