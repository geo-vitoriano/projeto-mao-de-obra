package br.com.maodeobra.dto.comparacao;

import br.com.maodeobra.dto.empresa.ContatoEmpresaResponse;
import br.com.maodeobra.dto.empresa.EmpresaResumoResponse;
import br.com.maodeobra.entity.enums.SituacaoCotacao;

import java.math.BigDecimal;
import java.time.Instant;

/** Resultado da escolha: cotação concluída e contatos da empresa liberados (RF-006-07, CA-006-03). */
public record EscolhaResponse(
        Long cotacaoId,
        SituacaoCotacao situacao,
        Long propostaId,
        int posicaoRanking,
        BigDecimal precoTotal,
        int prazoConclusaoDias,
        Instant escolhidaEm,
        EmpresaResumoResponse empresa,
        ContatoEmpresaResponse contato) {
}
