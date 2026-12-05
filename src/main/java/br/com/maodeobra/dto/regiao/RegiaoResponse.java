package br.com.maodeobra.dto.regiao;

import br.com.maodeobra.entity.enums.Uf;

public record RegiaoResponse(
        Long id,
        String cidade,
        Uf uf,
        boolean ativa) {
}
