package br.com.maodeobra.dto.empresa;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Filtros da listagem de empresas, recebidos como parâmetros da URL (RF-002-05).
 * Exemplo: {@code /api/admin/empresas?regiaoId=1&ativa=true&termo=alfa}.
 */
public record FiltroEmpresasRequest(
        @Positive(message = "Região inválida")
        Long regiaoId,

        Boolean ativa,

        @Size(max = 150, message = "O termo de busca deve ter até 150 caracteres")
        String termo) {
}
