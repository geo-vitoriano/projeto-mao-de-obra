package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.PesosCriterios;
import br.com.maodeobra.entity.Proposta;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Regra de escolha da empresa (spec 005): dá a cada proposta válida uma nota de 0 a 100,
 * combinando preço, prazo, forma de pagamento e marca com os pesos da cotação, e monta o ranking.
 * <p>
 * A classe não acessa banco nem tela: recebe as propostas e as preferências e devolve o ranking.
 * Quem busca os dados é o serviço da cotação. A escolha final é sempre do cliente (spec 006).
 */
@Component
public class CalculadoraIndicacao {

    /** Quantas propostas do topo recebem o selo de recomendada (RF-005-03). */
    public static final int MAXIMO_RECOMENDADAS = 3;

    private static final int CASAS_NOTA_FINAL = 1;
    private static final int CASAS_NOTA_CRITERIO = 3;
    private static final int CASAS_PESO = 1;

    /** Desempate (RN-005-09): maior nota, menor preço, menor prazo, registrada primeiro. */
    private static final Comparator<Avaliacao> ORDEM_RANKING = Comparator
            .comparing(Avaliacao::notaFinal, Comparator.reverseOrder())
            .thenComparing(a -> a.proposta().getPrecoTotal())
            .thenComparingInt(a -> a.proposta().getPrazoConclusaoDias())
            .thenComparing(a -> a.proposta().getCriadoEm(), Comparator.nullsLast(Comparator.<Instant>naturalOrder()))
            .thenComparing(a -> a.proposta().getId(), Comparator.nullsLast(Comparator.<Long>naturalOrder()));

    private final List<CriterioIndicacao> criterios;

    public CalculadoraIndicacao() {
        this(List.of(new CriterioPreco(), new CriterioPrazo(), new CriterioPagamento(), new CriterioMarca()));
    }

    CalculadoraIndicacao(List<CriterioIndicacao> criterios) {
        Set<Criterio> cobertos = criterios.stream().map(CriterioIndicacao::criterio).collect(Collectors.toSet());
        if (cobertos.size() != Criterio.values().length || criterios.size() != Criterio.values().length) {
            throw new IllegalArgumentException("Informe exatamente um critério para cada " + List.of(Criterio.values()));
        }
        this.criterios = List.copyOf(criterios);
    }

    /**
     * Calcula o ranking das propostas válidas.
     *
     * @param propostas    propostas da cotação; retiradas, substituídas e vencidas são descartadas (RN-005-10)
     * @param preferencias pesos e preferências do cliente
     * @param hoje         data de referência para saber se a proposta está vencida
     * @return ranking da melhor para a pior proposta; vazio se não houver proposta válida
     * @throws IllegalArgumentException se os pesos forem inválidos (RN-005-02)
     */
    public List<ResultadoIndicacao> calcular(Collection<Proposta> propostas,
                                             PreferenciasIndicacao preferencias,
                                             LocalDate hoje) {
        validarPesos(preferencias.pesos());

        List<Proposta> validas = propostas.stream()
                .filter(proposta -> proposta.isValida(hoje))
                .toList();
        if (validas.isEmpty()) {
            return List.of();
        }

        ContextoIndicacao contexto = new ContextoIndicacao(
                validas.stream().map(Proposta::getPrecoTotal).min(BigDecimal::compareTo).orElseThrow(),
                validas.stream().mapToInt(Proposta::getPrazoConclusaoDias).min().orElseThrow(),
                preferencias);
        Map<Criterio, Double> pesos = pesosEfetivos(preferencias);

        List<Avaliacao> ordenadas = validas.stream()
                .map(proposta -> avaliar(proposta, contexto, pesos))
                .sorted(ORDEM_RANKING)
                .toList();

        Map<Criterio, BigDecimal> pesosArredondados = arredondar(pesos, CASAS_PESO);
        List<ResultadoIndicacao> ranking = new ArrayList<>(ordenadas.size());
        for (int i = 0; i < ordenadas.size(); i++) {
            Avaliacao avaliacao = ordenadas.get(i);
            ranking.add(new ResultadoIndicacao(
                    avaliacao.proposta(),
                    i + 1,
                    i < MAXIMO_RECOMENDADAS,
                    avaliacao.notaFinal(),
                    arredondar(avaliacao.notas(), CASAS_NOTA_CRITERIO),
                    pesosArredondados));
        }
        return List.copyOf(ranking);
    }

    private Avaliacao avaliar(Proposta proposta, ContextoIndicacao contexto, Map<Criterio, Double> pesos) {
        Map<Criterio, Double> notas = new EnumMap<>(Criterio.class);
        double soma = 0.0;
        for (CriterioIndicacao criterio : criterios) {
            double nota = criterio.nota(proposta, contexto);
            notas.put(criterio.criterio(), nota);
            soma += nota * pesos.get(criterio.criterio());
        }
        // RN-005-08: nota final = 100 × Σ (nota × peso ÷ 100) = Σ (nota × peso)
        BigDecimal notaFinal = BigDecimal.valueOf(soma).setScale(CASAS_NOTA_FINAL, RoundingMode.HALF_UP);
        return new Avaliacao(proposta, notas, notaFinal);
    }

    /** RN-005-03: sem marcas preferidas, o peso da marca vai para os outros critérios, na proporção deles. */
    static Map<Criterio, Double> pesosEfetivos(PreferenciasIndicacao preferencias) {
        Map<Criterio, Double> pesos = new EnumMap<>(Criterio.class);
        for (Criterio criterio : Criterio.values()) {
            pesos.put(criterio, (double) criterio.pesoEm(preferencias.pesos()));
        }
        if (!preferencias.temMarcasPreferidas()) {
            double restante = 100.0 - pesos.put(Criterio.MARCA, 0.0);
            if (restante > 0) {
                pesos.replaceAll((criterio, peso) -> peso * 100.0 / restante);
            }
        }
        return pesos;
    }

    /** RN-005-02: pesos inteiros de 0 a 100, com soma 100. */
    public static void validarPesos(PesosCriterios pesos) {
        for (Criterio criterio : Criterio.values()) {
            int peso = criterio.pesoEm(pesos);
            if (peso < 0 || peso > 100) {
                throw new IllegalArgumentException("O peso de " + criterio + " deve estar entre 0 e 100");
            }
        }
        if (pesos.soma() != 100) {
            throw new IllegalArgumentException("A soma dos pesos deve ser 100");
        }
    }

    private static Map<Criterio, BigDecimal> arredondar(Map<Criterio, Double> valores, int casas) {
        Map<Criterio, BigDecimal> arredondados = new EnumMap<>(Criterio.class);
        valores.forEach((criterio, valor) ->
                arredondados.put(criterio, BigDecimal.valueOf(valor).setScale(casas, RoundingMode.HALF_UP)));
        return arredondados;
    }

    private record Avaliacao(Proposta proposta, Map<Criterio, Double> notas, BigDecimal notaFinal) {
    }
}
