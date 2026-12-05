package br.com.maodeobra.repository.projecao;

import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.Uf;

import java.time.Instant;

/** Dados de uma cotação usados no dashboard administrativo, sem dados pessoais (RN-007-04). */
public record ResumoCotacao(
        Long cotacaoId,
        SituacaoCotacao situacao,
        Instant criadoEm,
        Long regiaoId,
        String cidade,
        Uf uf,
        Integer posicaoRankingEscolhida) {
}
