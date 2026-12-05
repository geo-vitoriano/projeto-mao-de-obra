package br.com.maodeobra.business.empresa;

/** Validação de CNPJ pelos dígitos verificadores (RN-002-01). */
public final class Cnpj {

    private static final int[] PESOS_PRIMEIRO_DIGITO = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_SEGUNDO_DIGITO = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private Cnpj() {
    }

    /** Remove tudo o que não é dígito. Nulo vira vazio. */
    public static String somenteDigitos(String cnpj) {
        return cnpj == null ? "" : cnpj.replaceAll("\\D", "");
    }

    /** Aceita o CNPJ com ou sem pontuação. */
    public static boolean isValido(String cnpj) {
        String digitos = somenteDigitos(cnpj);
        if (digitos.length() != 14 || digitos.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(digitos, PESOS_PRIMEIRO_DIGITO) == digitos.charAt(12) - '0'
                && digitoVerificador(digitos, PESOS_SEGUNDO_DIGITO) == digitos.charAt(13) - '0';
    }

    private static int digitoVerificador(String digitos, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (digitos.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
