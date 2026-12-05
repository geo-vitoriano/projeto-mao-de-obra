package br.com.maodeobra.dto.proposta;

import br.com.maodeobra.entity.enums.TipoPagamento;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Forma de pagamento da proposta (RF-004-02). As combinações válidas de tipo, entrada e
 * parcelas (RN-004-06) são conferidas na camada business.
 */
public record PagamentoDto(
        @NotNull(message = "Informe o tipo de pagamento")
        TipoPagamento tipo,

        @Min(value = 0, message = "A entrada deve estar entre 0% e 100%")
        @Max(value = 100, message = "A entrada deve estar entre 0% e 100%")
        Integer percentualEntrada,

        @Min(value = 1, message = "O número de parcelas deve ser de 1 a 60")
        @Max(value = 60, message = "O número de parcelas deve ser de 1 a 60")
        Integer numeroParcelas,

        Boolean comJuros) {
}
