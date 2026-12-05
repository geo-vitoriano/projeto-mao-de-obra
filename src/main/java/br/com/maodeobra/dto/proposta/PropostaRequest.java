package br.com.maodeobra.dto.proposta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Registro e edição de proposta pelo ADMIN (RF-004-01, RF-004-03). Exemplo na spec 004.
 *
 * @param empresaId obrigatório no registro; na edição pode ser omitido (a empresa não muda)
 * @param validadeAte data até a qual a proposta vale; mínimo de 7 dias, conferido na camada business (RN-004-08)
 */
public record PropostaRequest(
        @Positive(message = "Empresa inválida")
        Long empresaId,

        @NotNull(message = "Informe o preço do material")
        @DecimalMin(value = "0", message = "O preço do material não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "O preço do material deve ter até 2 casas decimais")
        BigDecimal precoMaterial,

        @NotNull(message = "Informe o preço da mão de obra")
        @DecimalMin(value = "0", inclusive = false, message = "O preço da mão de obra deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "O preço da mão de obra deve ter até 2 casas decimais")
        BigDecimal precoMaoDeObra,

        @NotNull(message = "Informe o prazo de conclusão")
        @Min(value = 1, message = "O prazo de conclusão deve ser de 1 a 1.095 dias")
        @Max(value = 1095, message = "O prazo de conclusão deve ser de 1 a 1.095 dias")
        Integer prazoConclusaoDias,

        @NotNull(message = "Informe a forma de pagamento")
        @Valid
        PagamentoDto pagamento,

        @NotEmpty(message = "Informe pelo menos uma marca de material")
        @Size(max = 20, message = "Informe até 20 marcas")
        Set<@NotBlank(message = "Marca inválida") @Size(max = 80, message = "Cada marca deve ter até 80 caracteres") String> marcas,

        @NotNull(message = "Informe a validade da proposta")
        @Future(message = "A validade deve ser uma data futura")
        LocalDate validadeAte,

        @Size(max = 1000, message = "As observações devem ter até 1.000 caracteres")
        String observacoes) {
}
