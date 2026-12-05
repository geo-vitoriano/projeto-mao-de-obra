package br.com.maodeobra.business.empresa;

/**
 * Filtros da listagem de empresas (RF-002-05). Campos nulos não filtram.
 *
 * @param regiaoId empresas que atuam nesta região
 * @param ativa    situação da empresa
 * @param termo    trecho do nome fantasia, da razão social ou do CNPJ
 */
public record FiltroEmpresas(Long regiaoId, Boolean ativa, String termo) {

    public static FiltroEmpresas semFiltro() {
        return new FiltroEmpresas(null, null, null);
    }
}
