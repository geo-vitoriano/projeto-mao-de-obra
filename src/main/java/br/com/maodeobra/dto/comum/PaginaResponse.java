package br.com.maodeobra.dto.comum;

import java.util.List;

/**
 * Página de resultados (RNF-16: padrão 20 itens, máximo 100).
 *
 * @param conteudo        itens da página
 * @param pagina          número da página, a partir de 0
 * @param tamanho         itens por página
 * @param totalElementos  total de itens em todas as páginas
 * @param totalPaginas    total de páginas
 */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {

    public PaginaResponse {
        conteudo = List.copyOf(conteudo);
    }
}
