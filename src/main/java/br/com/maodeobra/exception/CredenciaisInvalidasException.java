package br.com.maodeobra.exception;

/** Login, senha ou refresh token inválidos (HTTP 401). */
public class CredenciaisInvalidasException extends NegocioException {

    public CredenciaisInvalidasException(String mensagem) {
        super(mensagem);
    }
}
