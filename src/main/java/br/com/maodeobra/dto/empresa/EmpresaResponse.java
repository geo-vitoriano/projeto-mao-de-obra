package br.com.maodeobra.dto.empresa;

import br.com.maodeobra.dto.regiao.RegiaoResponse;

import java.util.List;

/** Empresa completa, para as telas do ADMIN (RF-002-05). */
public record EmpresaResponse(
        Long id,
        String razaoSocial,
        String nomeFantasia,
        String cnpj,
        String email,
        String telefone,
        boolean ativa,
        List<RegiaoResponse> regioes) {

    public EmpresaResponse {
        regioes = List.copyOf(regioes);
    }
}
