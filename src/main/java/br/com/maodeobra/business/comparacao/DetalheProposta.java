package br.com.maodeobra.business.comparacao;

import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.entity.Proposta;

/**
 * Detalhe de uma proposta para o cliente (RF-006-04).
 *
 * @param proposta          proposta com empresa e marcas carregadas
 * @param resultado         posição e notas no ranking; nulo se a proposta estiver vencida
 * @param vencida           true se passou da validade
 * @param contatosLiberados true só para a proposta escolhida: e-mail e telefone da empresa podem ser exibidos (RN-006-06)
 */
public record DetalheProposta(Proposta proposta, ResultadoIndicacao resultado, boolean vencida, boolean contatosLiberados) {
}
