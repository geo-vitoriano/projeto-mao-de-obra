package br.com.maodeobra.dto.comparacao;

import br.com.maodeobra.business.comparacao.OrdenacaoPropostas;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Filtros e ordenação da lista de propostas, recebidos como parâmetros da URL (RF-006-02, RF-006-03).
 * Exemplo: {@code /api/cotacoes/10/propostas?ordenarPor=PRECO&prazoMax=60&marca=Tigre}.
 */
public record FiltroPropostasRequest(
        @DecimalMin(value = "0", inclusive = false, message = "O preço máximo deve ser maior que zero")
        BigDecimal precoMax,

        @Min(value = 1, message = "O prazo máximo deve ser de pelo menos 1 dia")
        Integer prazoMax,

        @Size(max = 80, message = "A marca deve ter até 80 caracteres")
        String marca,

        OrdenacaoPropostas ordenarPor) {
}
