package br.com.maodeobra.exception;

/** O recurso não existe ou não pertence ao usuário (HTTP 404). */
public class RecursoNaoEncontradoException extends NegocioException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
