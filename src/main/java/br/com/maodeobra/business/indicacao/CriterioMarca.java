package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Proposta;

import java.util.Set;

/**
 * RN-005-07: nota = marcas da proposta que estão nas preferências ÷ total de marcas preferidas.
 * Sem marcas preferidas, a nota é 0 e o peso da marca é redistribuído (RN-005-03).
 */
public class CriterioMarca implements CriterioIndicacao {

    @Override
    public Criterio criterio() {
        return Criterio.MARCA;
    }

    @Override
    public double nota(Proposta proposta, ContextoIndicacao contexto) {
        Set<String> preferidas = contexto.preferencias().marcasPreferidas();
        if (preferidas.isEmpty()) {
            return 0.0;
        }
        long atendidas = proposta.getMarcas().stream()
                .map(PreferenciasIndicacao::normalizarMarca)
                .distinct()
                .filter(preferidas::contains)
                .count();
        return (double) atendidas / preferidas.size();
    }
}
