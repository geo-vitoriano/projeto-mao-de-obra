package br.com.maodeobra.exception;

/**
 * Base das exceções lançadas pela camada business. Cada subclasse corresponde a um
 * código HTTP, aplicado pelo {@link TratadorGlobalExcecoes}. A mensagem vai para o usuário.
 */
public abstract class NegocioException extends RuntimeException {

    protected NegocioException(String mensagem) {
        super(mensagem);
    }
}
