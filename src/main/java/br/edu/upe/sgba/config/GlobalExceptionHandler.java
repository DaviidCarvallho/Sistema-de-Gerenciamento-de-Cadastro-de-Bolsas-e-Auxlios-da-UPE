package br.edu.upe.sgba.config;

import br.edu.upe.sgba.exception.ErrorResponse;
import br.edu.upe.sgba.exception.RecursoNaoEncontradoException;
import br.edu.upe.sgba.exception.RegraNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Base mínima de tratamento de erro (D2 — Checkpoint 3).
 *
 * <p>Mapeamentos:</p>
 * <ul>
 *   <li>Recurso inexistente ({@link RecursoNaoEncontradoException} e rotas não
 *       mapeadas — ex.: {@code GET /api/inexistente}) → <b>404</b>;</li>
 *   <li>Violação de regra de negócio/unicidade ({@link RegraNegocioException} e
 *       constraint violada) → <b>409</b> (ou <b>400</b> quando a regra for de
 *       argumento inválido — RN01, RN04, janelas);</li>
 *   <li>Argumento/payload inválido (tipo errado de path param, JSON malformado)
 *       → <b>400</b>.</li>
 * </ul>
 *
 * <p>Checkpoint 4 (Issue #15): completa o tratamento com Bean Validation
 * ({@code VALIDACAO_FALHOU}), upload ({@code ARQUIVO_INVALIDO} /
 * {@code ARQUIVO_MUITO_GRANDE}), {@code Content-Type} errado (415),
 * autenticação/autorização (401/403) e um fallback 500 que não vaza stack trace.
 * Este é o <b>único</b> {@code @RestControllerAdvice} do projeto.</p>
 *
 * <p>Toda resposta de erro segue o contrato {@code {status, erro, mensagem}}
 * ({@link ErrorResponse}); o detalhe por campo da validação vai dentro da
 * {@code mensagem}, separado por {@code "; "}.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponse> handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {
        log.debug("Recurso não encontrado: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse.de(ex));
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErrorResponse> handleRegraNegocio(RegraNegocioException ex) {
        log.debug("Regra de negócio violada [{}]: {}", ex.getCodigoErro(), ex.getMessage());
        return ResponseEntity.status(ex.getStatus()).body(ErrorResponse.de(ex));
    }

    /** Rota inexistente (qualquer caminho não mapeado) → 404 com ErrorCode padrão. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleRotaInexistente(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(404, "RECURSO_NAO_ENCONTRADO", "Rota não mapeada na aplicação"));
    }

    /** Path param com tipo inválido (ex.: id recebendo texto) → 400. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTipoParamInvalido(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.argumentoInvalido(
                        "Valor inválido para o parâmetro '%s'".formatted(ex.getName())));
    }

    /** Payload JSON malformado/ilegível → 400. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handlePayloadIlegivel(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.argumentoInvalido("Payload JSON malformado ou ilegível"));
    }

    /** Constraint violada (unicidade/FK não prevista como regra explícita) → 409. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleViolacaoIntegridade(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(409, "VIOLACAO_DE_INTEGRIDADE",
                        "Operação viola unicidade ou integridade dos dados"));
    }

    /**
     * Bean Validation (Issue #13) → 400 {@code VALIDACAO_FALHOU}. Cada violação vira
     * {@code "campo: mensagem"}; várias são unidas por {@code "; "} (ordem estável).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidacao(MethodArgumentNotValidException ex) {
        String detalhe = Stream.concat(
                        ex.getBindingResult().getFieldErrors().stream().map(this::descreverCampo),
                        ex.getBindingResult().getGlobalErrors().stream().map(this::descreverObjeto))
                .sorted()
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "VALIDACAO_FALHOU",
                        detalhe.isBlank() ? "Dados inválidos" : detalhe));
    }

    private String descreverCampo(FieldError e) {
        return "O campo '" + e.getField() + "' é inválido: " + e.getDefaultMessage();
    }

    private String descreverObjeto(ObjectError e) {
        return e.getDefaultMessage();
    }

    /** Multipart sem a parte esperada (ex.: {@code arquivo}) → 400 {@code ARQUIVO_INVALIDO}. */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleParteAusente(MissingServletRequestPartException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "ARQUIVO_INVALIDO",
                        "A parte '%s' do multipart é obrigatória".formatted(ex.getRequestPartName())));
    }

    /** Upload acima do limite do Spring (10 MB no edital / 5 MB no documento) → 400. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleTamanhoExcedido(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(400, "ARQUIVO_MUITO_GRANDE",
                        "O arquivo excede o tamanho máximo permitido"));
    }

    /** {@code Content-Type} não aceito pelo endpoint (ex.: text/plain num endpoint JSON) → 415. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNaoSuportado(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(new ErrorResponse(415, "MEDIA_TYPE_NAO_SUPORTADO",
                        "Content-Type não suportado; use application/json"));
    }

    /**
     * Papel insuficiente lançado dentro do controller (ex.: {@code @PreAuthorize}, Issue #16) → 403.
     * Sem este handler o fallback {@code Exception} o transformaria em 500.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAcessoNegado(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(403, "PERMISSAO_INSUFICIENTE",
                        "Seu perfil não permite acessar este recurso"));
    }

    /** Falta de autenticação lançada dentro do controller → 401 (mesmo corpo do entry point). */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleNaoAutenticado(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse(401, "NAO_AUTENTICADO",
                        "Autenticação necessária: faça login para continuar"));
    }
}
