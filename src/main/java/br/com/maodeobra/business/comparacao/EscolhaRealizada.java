package br.com.maodeobra.business.comparacao;

import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Proposta;

/**
 * Resultado da escolha (RF-006-07). A proposta vem com a empresa carregada,
 * cujos contatos agora podem ser exibidos ao cliente.
 */
public record EscolhaRealizada(Cotacao cotacao, Proposta proposta, int posicaoRanking) {
}
