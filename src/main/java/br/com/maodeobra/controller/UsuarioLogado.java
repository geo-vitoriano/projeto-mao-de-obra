package br.com.maodeobra.controller;

import br.com.maodeobra.exception.CredenciaisInvalidasException;
import org.springframework.security.oauth2.jwt.Jwt;

/** Lê o id do usuário logado a partir do token JWT (claim "sub"). */
final class UsuarioLogado {

    private UsuarioLogado() {
    }

    static Long id(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException | NullPointerException e) {
            throw new CredenciaisInvalidasException("Token inválido. Faça login novamente.");
        }
    }
}
