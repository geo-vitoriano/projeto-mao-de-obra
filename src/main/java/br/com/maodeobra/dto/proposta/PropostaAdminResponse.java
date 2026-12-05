package br.com.maodeobra.dto.proposta;

import br.com.maodeobra.dto.empresa.EmpresaResumoResponse;
import br.com.maodeobra.entity.enums.SituacaoProposta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

/** Proposta como o ADMIN vê, incluindo as substituídas e retiradas (RF-004-01 a RF-004-03). */
public record PropostaAdminResponse(
        Long id,
        Long cotacaoId,
        EmpresaResumoResponse empresa,
        BigDecimal precoMaterial,
        BigDecimal precoMaoDeObra,
        BigDecimal precoTotal,
        int prazoConclusaoDias,
        PagamentoDto pagamento,
        Set<String> marcas,
        LocalDate validadeAte,
        boolean vencida,
        String observacoes,
        SituacaoProposta situacao,
        Instant criadoEm) {

    public PropostaAdminResponse {
        marcas = Set.copyOf(marcas);
    }
}
