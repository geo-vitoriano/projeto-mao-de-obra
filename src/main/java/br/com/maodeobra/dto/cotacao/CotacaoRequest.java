package br.com.maodeobra.dto.cotacao;

import br.com.maodeobra.dto.comum.PesosDto;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoServico;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Criação de cotação (RF-003-01 a RF-003-03). Exemplo na spec 003.
 *
 * @param prazoPropostasDias nulo usa 7 dias (RN-003-03)
 * @param preferencias       opcional
 * @param pesos              nulo usa os pesos padrão (RN-005-01)
 */
public record CotacaoRequest(
        @NotNull(message = "Informe o tipo de serviço")
        TipoServico tipoServico,

        @NotNull(message = "Informe o tipo de imóvel")
        TipoImovel tipoImovel,

        @NotNull(message = "Informe a região")
        @Positive(message = "Região inválida")
        Long regiaoId,

        @NotNull(message = "Informe a área aproximada")
        @DecimalMin(value = "0", inclusive = false, message = "A área deve ser maior que 0")
        @DecimalMax(value = "10000", message = "A área deve ser de no máximo 10.000 m²")
        @Digits(integer = 5, fraction = 2, message = "A área deve ter até 2 casas decimais")
        BigDecimal areaM2,

        @NotBlank(message = "Descreva a obra")
        @Size(min = 20, max = 2000, message = "A descrição deve ter de 20 a 2.000 caracteres")
        String descricao,

        @Min(value = 3, message = "O prazo para receber propostas deve ser de 3 a 30 dias")
        @Max(value = 30, message = "O prazo para receber propostas deve ser de 3 a 30 dias")
        Integer prazoPropostasDias,

        @Valid
        PreferenciasDto preferencias,

        @Valid
        PesosDto pesos) {
}
