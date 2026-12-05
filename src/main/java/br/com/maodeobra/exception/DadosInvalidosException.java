package br.com.maodeobra.exception;

/** Um dado informado é inválido, por exemplo CNPJ ou senha fora da regra (HTTP 400). */
public class DadosInvalidosException extends NegocioException {

    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
