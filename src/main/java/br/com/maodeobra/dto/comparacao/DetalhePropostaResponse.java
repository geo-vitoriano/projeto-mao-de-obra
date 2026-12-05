package br.com.maodeobra.dto.comparacao;

import br.com.maodeobra.dto.empresa.ContatoEmpresaResponse;
import br.com.maodeobra.dto.empresa.EmpresaResumoResponse;
import br.com.maodeobra.dto.proposta.PagamentoDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Detalhe de uma proposta para o cliente (RF-006-04).
 *
 * @param contato    nulo até o cliente escolher esta proposta (RN-006-06)
 * @param vencida    proposta vencida aparece marcada e não pode ser escolhida (RN-004-08)
 * @param posicao    nulo se a proposta estiver vencida (fora do ranking)
 * @param notaFinal  nulo se a proposta estiver vencida
 * @param notas      nulo se a proposta estiver vencida
 */
public record DetalhePropostaResponse(
        Long propostaId,
        EmpresaResumoResponse empresa,
        ContatoEmpresaResponse contato,
        BigDecimal precoMaterial,
        BigDecimal precoMaoDeObra,
        BigDecimal precoTotal,
        int prazoConclusaoDias,
        PagamentoDto pagamento,
        Set<String> marcas,
        LocalDate validadeAte,
        boolean vencida,
        String observacoes,
        Integer posicao,
        boolean recomendada,
        BigDecimal notaFinal,
        ValoresCriteriosResponse notas) {

    public DetalhePropostaResponse {
        marcas = Set.copyOf(marcas);
    }
}
