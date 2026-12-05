package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.PesosCriterios;
import br.com.maodeobra.entity.enums.TipoPagamento;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * O que o cliente informou na cotação e que influencia a indicação: pesos e preferências.
 * Separado da entidade Cotacao para que a regra possa ser testada sem banco.
 *
 * @param pesos                   pesos dos critérios, soma 100 (RN-005-02)
 * @param marcasPreferidas        marcas preferidas, já normalizadas (minúsculas, sem espaços nas pontas)
 * @param prazoMaximoObraDias     prazo máximo desejado para a obra, ou null
 * @param formaPagamentoPreferida forma de pagamento preferida, ou null
 */
public record PreferenciasIndicacao(
        PesosCriterios pesos,
        Set<String> marcasPreferidas,
        Integer prazoMaximoObraDias,
        TipoPagamento formaPagamentoPreferida) {

    public PreferenciasIndicacao {
        Objects.requireNonNull(pesos, "pesos");
        marcasPreferidas = marcasPreferidas == null
                ? Set.of()
                : marcasPreferidas.stream()
                        .map(PreferenciasIndicacao::normalizarMarca)
                        .filter(marca -> !marca.isEmpty())
                        .collect(Collectors.toUnmodifiableSet());
    }

    public static PreferenciasIndicacao de(Cotacao cotacao) {
        return new PreferenciasIndicacao(
                cotacao.getPesos(),
                cotacao.getMarcasPreferidas(),
                cotacao.getPrazoMaximoObraDias(),
                cotacao.getFormaPagamentoPreferida());
    }

    public boolean temMarcasPreferidas() {
        return !marcasPreferidas.isEmpty();
    }

    /** Marcas são comparadas sem diferença de maiúsculas e sem espaços nas pontas. */
    static String normalizarMarca(String marca) {
        return marca == null ? "" : marca.trim().toLowerCase(Locale.ROOT);
    }
}
