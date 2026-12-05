package br.com.maodeobra.dto.cotacao;

import br.com.maodeobra.entity.enums.TipoPagamento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** Preferências opcionais do cliente na cotação (RF-003-02). */
public record PreferenciasDto(
        @Size(max = 20, message = "Informe até 20 marcas")
        Set<@NotBlank(message = "Marca inválida") @Size(max = 80, message = "Cada marca deve ter até 80 caracteres") String> marcas,

        @Min(value = 1, message = "O prazo máximo da obra deve ser de pelo menos 1 dia")
        Integer prazoMaximoObraDias,

        TipoPagamento formaPagamento) {
}
