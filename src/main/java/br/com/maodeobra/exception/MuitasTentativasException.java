package br.com.maodeobra.exception;

/** Login bloqueado após tentativas erradas demais (HTTP 429, RN-001-06). */
public class MuitasTentativasException extends NegocioException {

    public MuitasTentativasException(String mensagem) {
        super(mensagem);
    }
}
