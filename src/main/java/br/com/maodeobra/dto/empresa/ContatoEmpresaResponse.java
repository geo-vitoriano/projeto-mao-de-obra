package br.com.maodeobra.dto.empresa;

/** Contatos da empresa, liberados ao cliente só depois da escolha (RF-006-07, RN-006-06). */
public record ContatoEmpresaResponse(String email, String telefone) {
}
