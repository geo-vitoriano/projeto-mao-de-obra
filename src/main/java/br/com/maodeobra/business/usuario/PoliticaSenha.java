package br.com.maodeobra.business.usuario;

import br.com.maodeobra.exception.DadosInvalidosException;

/** RN-001-02: no mínimo 8 caracteres, com pelo menos uma letra e um número. */
public final class PoliticaSenha {

    public static final int TAMANHO_MINIMO = 8;
    static final String MENSAGEM = "A senha deve ter no mínimo 8 caracteres, com pelo menos uma letra e um número";

    private PoliticaSenha() {
    }

    public static void validar(String senha) {
        if (senha == null
                || senha.length() < TAMANHO_MINIMO
                || senha.chars().noneMatch(Character::isLetter)
                || senha.chars().noneMatch(Character::isDigit)) {
            throw new DadosInvalidosException(MENSAGEM);
        }
    }
}
