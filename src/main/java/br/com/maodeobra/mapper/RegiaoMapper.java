package br.com.maodeobra.mapper;

import br.com.maodeobra.dto.regiao.RegiaoResponse;
import br.com.maodeobra.entity.Regiao;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Regiões (spec 002). */
@Component
public class RegiaoMapper {

    private static final Comparator<Regiao> POR_UF_E_CIDADE = Comparator
            .comparing(Regiao::getUf)
            .thenComparing(Regiao::getCidade, String.CASE_INSENSITIVE_ORDER);

    public RegiaoResponse toResponse(Regiao regiao) {
        return new RegiaoResponse(regiao.getId(), regiao.getCidade(), regiao.getUf(), regiao.isAtiva());
    }

    /** Lista ordenada por UF e cidade. */
    public List<RegiaoResponse> toResponse(Collection<Regiao> regioes) {
        return regioes.stream().sorted(POR_UF_E_CIDADE).map(this::toResponse).toList();
    }
}
