package br.com.maodeobra.dto.comparacao;

import br.com.maodeobra.dto.empresa.EmpresaResumoResponse;
import br.com.maodeobra.dto.proposta.PagamentoDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Uma proposta na lista do cliente, com sua posição no ranking (RF-006-01, contrato da spec 005).
 * Sem os contatos da empresa, que só aparecem depois da escolha (RN-006-06).
 */
public record PropostaRankingResponse(
        Long propostaId,
        EmpresaResumoResponse empresa,
        int posicao,
        boolean recomendada,
        BigDecimal notaFinal,
        ValoresCriteriosResponse notas,
        ValoresCriteriosResponse pesos,
        BigDecimal precoMaterial,
        BigDecimal precoMaoDeObra,
        BigDecimal precoTotal,
        int prazoConclusaoDias,
        PagamentoDto pagamento,
        Set<String> marcas,
        LocalDate validadeAte) {

    public PropostaRankingResponse {
        marcas = Set.copyOf(marcas);
    }
}
