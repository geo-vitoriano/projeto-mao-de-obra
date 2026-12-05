package br.com.maodeobra.exception;

/** Os dados são válidos, mas a operação viola uma regra de negócio (HTTP 422). */
public class RegraNegocioException extends NegocioException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
