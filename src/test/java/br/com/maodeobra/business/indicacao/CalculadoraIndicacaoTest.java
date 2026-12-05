package br.com.maodeobra.business.indicacao;

import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.FormaPagamento;
import br.com.maodeobra.entity.PesosCriterios;
import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.entity.enums.TipoPagamento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Critérios de aceitação da spec 005 (docs/specs/005-regra-indicacao.md). */
class CalculadoraIndicacaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 5);
    private static final Set<String> TIGRE_E_DECA = Set.of("Tigre", "Deca");

    private final CalculadoraIndicacao calculadora = new CalculadoraIndicacao();

    // Cenário do exemplo da spec 005
    private final Proposta alfa = proposta("Alfa", "20000.00", "15000.00", 45,
            new FormaPagamento(TipoPagamento.ENTRADA_MAIS_PARCELAS, 20, 10, false), "Tigre");
    private final Proposta beta = proposta("Beta", "18000.00", "12000.00", 60,
            new FormaPagamento(TipoPagamento.A_VISTA, 100, 1, false), "Tigre", "Deca");
    private final Proposta gama = proposta("Gama", "25000.00", "15000.00", 50,
            new FormaPagamento(TipoPagamento.PARCELADO, 0, 12, false), "Deca");

    @Test
    @DisplayName("CA-005-01: pesos padrão ordenam Alfa, Gama, Beta e recomendam as três")
    void rankingComPesosPadrao() {
        List<ResultadoIndicacao> ranking = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, alfa, beta, gama);

        assertThat(ranking).extracting(r -> r.proposta().getEmpresa().getNomeFantasia())
                .containsExactly("Alfa", "Gama", "Beta");
        assertThat(ranking).extracting(ResultadoIndicacao::notaFinal)
                .containsExactly(nota("85.2"), nota("80.0"), nota("79.5"));
        assertThat(ranking).extracting(ResultadoIndicacao::posicao).containsExactly(1, 2, 3);
        assertThat(ranking).allMatch(ResultadoIndicacao::recomendada);
    }

    @Test
    @DisplayName("Notas por critério da Alfa conferem com o exemplo da spec")
    void notasPorCriterioDaAlfa() {
        ResultadoIndicacao primeiro = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, alfa, beta, gama).getFirst();

        assertThat(primeiro.notas().get(Criterio.PRECO)).isEqualByComparingTo("0.857");
        assertThat(primeiro.notas().get(Criterio.PRAZO)).isEqualByComparingTo("1.000");
        assertThat(primeiro.notas().get(Criterio.PAGAMENTO)).isEqualByComparingTo("0.820");
        assertThat(primeiro.notas().get(Criterio.MARCA)).isEqualByComparingTo("0.500");
    }

    @Test
    @DisplayName("CA-005-02: com peso maior no preço, Beta passa a liderar")
    void rankingComPesoMaiorNoPreco() {
        List<ResultadoIndicacao> ranking = calcular(new PesosCriterios(80, 10, 5, 5), TIGRE_E_DECA, alfa, beta, gama);

        assertThat(ranking).extracting(r -> r.proposta().getEmpresa().getNomeFantasia())
                .containsExactly("Beta", "Alfa", "Gama");
        assertThat(ranking).extracting(ResultadoIndicacao::notaFinal)
                .containsExactly(nota("92.8"), nota("85.2"), nota("76.5"));
    }

    @Test
    @DisplayName("CA-005-03: pesos que não somam 100 são rejeitados")
    void pesosQueNaoSomam100() {
        assertThatThrownBy(() -> calcular(new PesosCriterios(50, 25, 10, 5), TIGRE_E_DECA, alfa))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A soma dos pesos deve ser 100");
    }

    @Test
    @DisplayName("CA-005-04: sem marcas preferidas, o peso da marca é redistribuído")
    void redistribuiPesoDaMarca() {
        ResultadoIndicacao resultado = calcular(PesosCriterios.padrao(), Set.of(), alfa, beta, gama).getFirst();

        assertThat(resultado.pesosEfetivos().get(Criterio.PRECO)).isEqualByComparingTo("55.6");
        assertThat(resultado.pesosEfetivos().get(Criterio.PRAZO)).isEqualByComparingTo("27.8");
        assertThat(resultado.pesosEfetivos().get(Criterio.PAGAMENTO)).isEqualByComparingTo("16.7");
        assertThat(resultado.pesosEfetivos().get(Criterio.MARCA)).isEqualByComparingTo("0.0");
    }

    @Test
    @DisplayName("CA-005-05: empate na nota final é decidido pelo menor preço total")
    void desempatePorMenorPreco() {
        FormaPagamento aVista = new FormaPagamento(TipoPagamento.A_VISTA, 100, 1, false);
        // Pesos só no prazo: as duas têm o mesmo prazo e, portanto, a mesma nota final
        Proposta cara = proposta("Cara", "30000.00", "10000.00", 30, aVista, "Tigre");
        Proposta barata = proposta("Barata", "20000.00", "10000.00", 30, aVista, "Tigre");

        List<ResultadoIndicacao> ranking = calcular(new PesosCriterios(0, 100, 0, 0), TIGRE_E_DECA, cara, barata);

        assertThat(ranking.get(0).notaFinal()).isEqualByComparingTo(ranking.get(1).notaFinal());
        assertThat(ranking).extracting(r -> r.proposta().getEmpresa().getNomeFantasia())
                .containsExactly("Barata", "Cara");
    }

    @Test
    @DisplayName("CA-005-06: proposta vencida sai do ranking e do cálculo do menor preço")
    void propostaVencidaNaoEntra() {
        beta.setValidadeAte(HOJE.minusDays(1));

        List<ResultadoIndicacao> ranking = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, alfa, beta, gama);

        assertThat(ranking).extracting(r -> r.proposta().getEmpresa().getNomeFantasia())
                .containsExactly("Alfa", "Gama");
        assertThat(ranking.getFirst().notas().get(Criterio.PRECO)).isEqualByComparingTo("1.000");
    }

    @Test
    @DisplayName("RN-005-10: propostas retiradas ou substituídas não entram no ranking")
    void propostasInativasNaoEntram() {
        beta.setSituacao(SituacaoProposta.RETIRADA);
        gama.setSituacao(SituacaoProposta.SUBSTITUIDA);

        List<ResultadoIndicacao> ranking = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, alfa, beta, gama);

        assertThat(ranking).extracting(r -> r.proposta().getEmpresa().getNomeFantasia()).containsExactly("Alfa");
    }

    @Test
    @DisplayName("RN-005-11: com uma única proposta válida, preço e prazo têm nota máxima")
    void umaUnicaProposta() {
        ResultadoIndicacao unico = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, gama).getFirst();

        assertThat(unico.notas().get(Criterio.PRECO)).isEqualByComparingTo("1.000");
        assertThat(unico.notas().get(Criterio.PRAZO)).isEqualByComparingTo("1.000");
        assertThat(unico.recomendada()).isTrue();
    }

    @Test
    @DisplayName("Sem propostas válidas, o ranking fica vazio")
    void semPropostasValidas() {
        alfa.setSituacao(SituacaoProposta.RETIRADA);

        assertThat(calcular(PesosCriterios.padrao(), TIGRE_E_DECA, alfa)).isEmpty();
    }

    @Test
    @DisplayName("RF-005-03: só as 3 primeiras propostas são recomendadas")
    void apenasTresRecomendadas() {
        Proposta delta = proposta("Delta", "30000.00", "20000.00", 90,
                new FormaPagamento(TipoPagamento.A_VISTA, 100, 1, true), "Outra");

        List<ResultadoIndicacao> ranking = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, alfa, beta, gama, delta);

        assertThat(ranking).extracting(ResultadoIndicacao::recomendada).containsExactly(true, true, true, false);
    }

    @Test
    @DisplayName("RN-005-05: prazo acima do máximo desejado tem a nota de prazo reduzida à metade")
    void penalidadePrazoMaximo() {
        PreferenciasIndicacao preferencias =
                new PreferenciasIndicacao(PesosCriterios.padrao(), TIGRE_E_DECA, 50, null);

        List<ResultadoIndicacao> ranking = calculadora.calcular(List.of(alfa, beta, gama), preferencias, HOJE);

        ResultadoIndicacao resultadoBeta = ranking.stream()
                .filter(r -> r.proposta() == beta).findFirst().orElseThrow();
        assertThat(resultadoBeta.notas().get(Criterio.PRAZO)).isEqualByComparingTo("0.375"); // 0,75 × 0,5
    }

    @Test
    @DisplayName("RN-005-06: juros reduzem a nota de pagamento e a forma preferida ganha bônus")
    void notaDePagamentoComJurosEPreferencia() {
        Proposta comJuros = proposta("Juros", "20000.00", "10000.00", 30,
                new FormaPagamento(TipoPagamento.PARCELADO, 0, 12, true), "Tigre");
        PreferenciasIndicacao preferencias =
                new PreferenciasIndicacao(PesosCriterios.padrao(), TIGRE_E_DECA, null, TipoPagamento.A_VISTA);

        List<ResultadoIndicacao> ranking = calculadora.calcular(List.of(comJuros, beta), preferencias, HOJE);

        ResultadoIndicacao juros = ranking.stream().filter(r -> r.proposta() == comJuros).findFirst().orElseThrow();
        ResultadoIndicacao aVista = ranking.stream().filter(r -> r.proposta() == beta).findFirst().orElseThrow();
        assertThat(juros.notas().get(Criterio.PAGAMENTO)).isEqualByComparingTo("0.800"); // 1,0 × 0,8
        assertThat(aVista.notas().get(Criterio.PAGAMENTO)).isEqualByComparingTo("0.150"); // 0,05 + 0,1
    }

    @Test
    @DisplayName("RN-005-07: marcas são comparadas sem diferença de maiúsculas e espaços")
    void marcasSemDiferencaDeMaiusculas() {
        Proposta variacao = proposta("Variacao", "20000.00", "10000.00", 30,
                new FormaPagamento(TipoPagamento.A_VISTA, 100, 1, false), " TIGRE ", "deca");

        ResultadoIndicacao resultado = calcular(PesosCriterios.padrao(), TIGRE_E_DECA, variacao).getFirst();

        assertThat(resultado.notas().get(Criterio.MARCA)).isEqualByComparingTo("1.000");
    }

    private List<ResultadoIndicacao> calcular(PesosCriterios pesos, Set<String> marcasPreferidas, Proposta... propostas) {
        PreferenciasIndicacao preferencias = new PreferenciasIndicacao(pesos, marcasPreferidas, null, null);
        return calculadora.calcular(List.of(propostas), preferencias, HOJE);
    }

    private static Proposta proposta(String empresa, String material, String maoDeObra, int prazoDias,
                                     FormaPagamento pagamento, String... marcas) {
        Empresa e = new Empresa();
        e.setNomeFantasia(empresa);

        Proposta p = new Proposta();
        p.setEmpresa(e);
        p.setPrecoMaterial(new BigDecimal(material));
        p.setPrecoMaoDeObra(new BigDecimal(maoDeObra));
        p.setPrazoConclusaoDias(prazoDias);
        p.setPagamento(pagamento);
        p.definirMarcas(Set.of(marcas));
        p.setValidadeAte(HOJE.plusDays(30));
        return p;
    }

    private static BigDecimal nota(String valor) {
        return new BigDecimal(valor);
    }
}
