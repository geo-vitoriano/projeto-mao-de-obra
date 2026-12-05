package br.com.maodeobra.business.proposta;

import br.com.maodeobra.entity.enums.TipoPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Dados para registrar ou editar uma proposta (RF-004-01, RF-004-02).
 * Na edição, a empresa não muda: empresaId deve ser nulo ou igual ao da proposta.
 */
public record DadosProposta(
        Long empresaId,
        BigDecimal precoMaterial,
        BigDecimal precoMaoDeObra,
        Integer prazoConclusaoDias,
        TipoPagamento tipoPagamento,
        Integer percentualEntrada,
        Integer numeroParcelas,
        Boolean comJuros,
        Set<String> marcas,
        LocalDate validadeAte,
        String observacoes) {
}
