package br.com.maodeobra.mapper;

import br.com.maodeobra.dto.comum.PaginaResponse;
import org.springframework.data.domain.Page;

import java.util.function.Function;

/** Converte uma página do Spring Data no formato de resposta da API (RNF-16). */
public final class Paginas {

    private Paginas() {
    }

    public static <E, D> PaginaResponse<D> de(Page<E> pagina, Function<E, D> conversor) {
        return new PaginaResponse<>(
                pagina.getContent().stream().map(conversor).toList(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }
}
