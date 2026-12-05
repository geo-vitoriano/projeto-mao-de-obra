package br.com.maodeobra.exception;

/** O dado já existe, por exemplo e-mail ou CNPJ repetido (HTTP 409). */
public class ConflitoException extends NegocioException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
