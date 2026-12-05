package br.com.maodeobra.business.empresa;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** RN-002-01: validação do CNPJ pelos dígitos verificadores. */
class CnpjTest {

    @ParameterizedTest
    @ValueSource(strings = {"11.222.333/0001-81", "11222333000181"})
    void aceitaCnpjValidoComOuSemPontuacao(String cnpj) {
        assertThat(Cnpj.isValido(cnpj)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"11.111.111/1111-11", "11.222.333/0001-82", "1122233300018", "", "abc"})
    void rejeitaCnpjInvalido(String cnpj) {
        assertThat(Cnpj.isValido(cnpj)).isFalse();
    }

    @Test
    void rejeitaNulo() {
        assertThat(Cnpj.isValido(null)).isFalse();
    }

    @Test
    void removePontuacao() {
        assertThat(Cnpj.somenteDigitos("11.222.333/0001-81")).isEqualTo("11222333000181");
    }
}
