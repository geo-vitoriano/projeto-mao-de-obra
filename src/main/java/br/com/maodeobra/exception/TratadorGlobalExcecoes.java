package br.com.maodeobra.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Converte exceções em respostas de erro no formato Problem Details (RFC 9457),
 * com os códigos HTTP usados nos critérios de aceitação das specs.
 * <p>
 * Herda o tratamento padrão do Spring MVC, para que erros como JSON malformado,
 * parâmetro com tipo errado e método HTTP não suportado também sigam esse formato.
 */
@RestControllerAdvice
public class TratadorGlobalExcecoes extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorGlobalExcecoes.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail conflito(ConflitoException e) {
        return problema(HttpStatus.CONFLICT, "Conflito", e.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    ProblemDetail regraNegocio(RegraNegocioException e) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio", e.getMessage());
    }

    @ExceptionHandler(DadosInvalidosException.class)
    ProblemDetail dadosInvalidos(DadosInvalidosException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", e.getMessage());
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException e) {
        return problema(HttpStatus.UNAUTHORIZED, "Não autenticado", e.getMessage());
    }

    @ExceptionHandler(MuitasTentativasException.class)
    ProblemDetail muitasTentativas(MuitasTentativasException e) {
        return problema(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas", e.getMessage());
    }

    /** Ordenação da paginação por um campo que não existe, por exemplo ?sort=xyz. */
    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail ordenacaoInvalida(PropertyReferenceException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Ordenação por campo inexistente: " + e.getPropertyName());
    }

    /** Duas operações alteraram o mesmo registro ao mesmo tempo, por exemplo duas escolhas na mesma cotação. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concorrencia(ObjectOptimisticLockingFailureException e) {
        return problema(HttpStatus.CONFLICT, "Conflito",
                "O registro foi alterado por outra operação. Atualize a página e tente novamente.");
    }

    /** Violação de restrição do banco (por exemplo, e-mail único) que escapou da verificação prévia. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integridade(DataIntegrityViolationException e) {
        LOG.warn("Violação de integridade no banco", e);
        return problema(HttpStatus.CONFLICT, "Conflito", "O registro conflita com um dado já existente.");
    }

    /** Erros de Bean Validation nos DTOs: devolve a lista de campos com problema. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Um ou mais campos são inválidos");
        List<Map<String, String>> campos = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(erro -> campos.add(Map.of(
                "campo", erro.getField(),
                "mensagem", Objects.requireNonNullElse(erro.getDefaultMessage(), "valor inválido"))));
        ex.getBindingResult().getGlobalErrors().forEach(erro -> campos.add(Map.of(
                "campo", erro.getObjectName(),
                "mensagem", Objects.requireNonNullElse(erro.getDefaultMessage(), "valor inválido"))));
        problema.setProperty("campos", campos);
        return handleExceptionInternal(ex, problema, headers, HttpStatus.BAD_REQUEST, request);
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        return problema;
    }
}
