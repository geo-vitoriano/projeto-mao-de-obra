package br.com.maodeobra.dto.comum;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Pesos dos critérios de indicação: inteiros de 0 a 100, com soma 100 (RN-005-02). */
public record PesosDto(
        @NotNull(message = "Informe o peso do preço")
        @Min(value = 0, message = "O peso do preço deve estar entre 0 e 100")
        @Max(value = 100, message = "O peso do preço deve estar entre 0 e 100")
        Integer preco,

        @NotNull(message = "Informe o peso do prazo")
        @Min(value = 0, message = "O peso do prazo deve estar entre 0 e 100")
        @Max(value = 100, message = "O peso do prazo deve estar entre 0 e 100")
        Integer prazo,

        @NotNull(message = "Informe o peso da forma de pagamento")
        @Min(value = 0, message = "O peso da forma de pagamento deve estar entre 0 e 100")
        @Max(value = 100, message = "O peso da forma de pagamento deve estar entre 0 e 100")
        Integer pagamento,

        @NotNull(message = "Informe o peso da marca")
        @Min(value = 0, message = "O peso da marca deve estar entre 0 e 100")
        @Max(value = 100, message = "O peso da marca deve estar entre 0 e 100")
        Integer marca) {

    /** CA-005-03. Campos nulos já são apontados pelo @NotNull. Não aparece no JSON. */
    @JsonIgnore
    @AssertTrue(message = "A soma dos pesos deve ser 100")
    public boolean isSomaCem() {
        if (preco == null || prazo == null || pagamento == null || marca == null) {
            return true;
        }
        return preco + prazo + pagamento + marca == 100;
    }
}
