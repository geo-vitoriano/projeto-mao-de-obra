package br.com.maodeobra.business.empresa;

import java.util.Set;

/** Dados para criar ou alterar uma empresa (RF-002-02, RF-002-03). */
public record DadosEmpresa(
        String razaoSocial,
        String nomeFantasia,
        String cnpj,
        String email,
        String telefone,
        Set<Long> regiaoIds) {
}
