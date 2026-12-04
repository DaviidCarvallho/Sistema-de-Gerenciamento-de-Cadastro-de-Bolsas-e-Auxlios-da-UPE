package br.edu.upe.sgba.config;

import br.edu.upe.sgba.exception.ErrorResponse;
import br.edu.upe.sgba.exception.RecursoNaoEncontradoException;
import br.edu.upe.sgba.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unitária do handler base D2: cada exceção do domínio mapeia para o status
 * e o contrato de body acordado (status, erro, mensagem).
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    /** RecursoNaoEncontradoException vira 404 no formato de erro padrão. */
    @Test
    void recursoNaoEncontrado_deveMapear404() {
        ResponseEntity<ErrorResponse> resp = handler.handleRecursoNaoEncontrado(
                RecursoNaoEncontradoException.porId("Submissao", 7L));

        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
        assertEquals(404, resp.getBody().status());
        assertEquals("RECURSO_NAO_ENCONTRADO", resp.getBody().erro());
        assertEquals("Submissao não encontrado(a) para o id 7", resp.getBody().mensagem());
    }

    /** RegraNegocioException usa o status da própria exceção, e 409 quando nenhum é informado. */
    @Test
    void regraNegocio_deveUsarStatusDaExcecao_409PorPadrao() {
        RegraNegocioException ex = new RegraNegocioException("SUBMISSAO_DUPLICADA",
                "Aluno já possui submissão para este edital");

        ResponseEntity<ErrorResponse> resp = handler.handleRegraNegocio(ex);

        assertEquals(HttpStatus.CONFLICT, resp.getStatusCode());
        assertEquals(409, resp.getBody().status());
        assertEquals("SUBMISSAO_DUPLICADA", resp.getBody().erro());
    }

    /** RegraNegocioException de argumento inválido vira 400. */
    @Test
    void regraNegocio_argumentoInvalido_deveMapear400() {
        RegraNegocioException ex = new RegraNegocioException(HttpStatus.BAD_REQUEST,
                "EMAIL_INSTITUCIONAL_INVALIDO", "O e-mail deve terminar em @upe.br");

        ResponseEntity<ErrorResponse> resp = handler.handleRegraNegocio(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals(400, resp.getBody().status());
        assertEquals("EMAIL_INSTITUCIONAL_INVALIDO", resp.getBody().erro());
    }

    /** Rota inexistente vira 404 com o corpo de erro padrão. */
    @Test
    void rotaInexistente_deveMapear404ComErrorResponse() {
        NoResourceFoundException ex = new NoResourceFoundException(HttpMethod.GET, "/api/inexistente", "/api/inexistente");

        ResponseEntity<ErrorResponse> resp = handler.handleRotaInexistente(ex);

        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
        assertEquals(404, resp.getBody().status());
        assertEquals("RECURSO_NAO_ENCONTRADO", resp.getBody().erro());
    }

    // ------------------------- Issue #15 -------------------------

    /** DTO de teste com campos validados (@NotNull/@NotBlank) para provocar erro de validação. */
    private record Dto(Long editalId, String titulo) {}

    /** Falha do Bean Validation vira 400 e a mensagem cita o nome de cada campo inválido. */
    @Test
    void validacao_deveMapear400ComNomeDosCamposNaMensagem() throws NoSuchMethodException {
        BeanPropertyBindingResult br = new BeanPropertyBindingResult(new Dto(null, ""), "dto");
        br.rejectValue("editalId", "NotNull", "O edital é obrigatório");
        br.rejectValue("titulo", "NotBlank", "O título do projeto é obrigatório");
        MethodParameter parametro = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("dummy", Dto.class), 0);

        ResponseEntity<ErrorResponse> resp = handler.handleValidacao(
                new MethodArgumentNotValidException(parametro, br));

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals(400, resp.getBody().status());
        assertEquals("VALIDACAO_FALHOU", resp.getBody().erro());
        assertEquals("O campo 'editalId' é inválido: O edital é obrigatório; "
                + "O campo 'titulo' é inválido: O título do projeto é obrigatório", resp.getBody().mensagem());
    }

    /** Método auxiliar só para o teste obter os metadados de parâmetro (@Valid) usados na validação. */
    @SuppressWarnings("unused")
    private void dummy(Dto dto) {}

    /** Multipart sem a parte esperada vira 400 ARQUIVO_INVALIDO. */
    @Test
    void parteMultipartAusente_deveMapear400ArquivoInvalido() {
        ResponseEntity<ErrorResponse> resp = handler.handleParteAusente(
                new MissingServletRequestPartException("arquivo"));

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals("ARQUIVO_INVALIDO", resp.getBody().erro());
        assertTrue(resp.getBody().mensagem().contains("arquivo"));
    }

    /** Upload acima do limite vira 400 ARQUIVO_MUITO_GRANDE. */
    @Test
    void uploadGrande_deveMapear400ArquivoMuitoGrande() {
        ResponseEntity<ErrorResponse> resp = handler.handleTamanhoExcedido(new MaxUploadSizeExceededException(10));

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals(400, resp.getBody().status());
        assertEquals("ARQUIVO_MUITO_GRANDE", resp.getBody().erro());
    }

    /** Content-Type não suportado vira 415. */
    @Test
    void mediaTypeErrado_deveMapear415() {
        ResponseEntity<ErrorResponse> resp = handler.handleMediaTypeNaoSuportado(
                new HttpMediaTypeNotSupportedException(MediaType.TEXT_PLAIN, java.util.List.of(MediaType.APPLICATION_JSON)));

        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, resp.getStatusCode());
        assertEquals(415, resp.getBody().status());
        assertEquals("MEDIA_TYPE_NAO_SUPORTADO", resp.getBody().erro());
    }

    /** AccessDeniedException vira 403 PERMISSAO_INSUFICIENTE. */
    @Test
    void acessoNegado_deveMapear403() {
        ResponseEntity<ErrorResponse> resp = handler.handleAcessoNegado(new AccessDeniedException("negado"));

        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        assertEquals(403, resp.getBody().status());
        assertEquals("PERMISSAO_INSUFICIENTE", resp.getBody().erro());
    }

    /** Falta de autenticação vira 401 NAO_AUTENTICADO. */
    @Test
    void naoAutenticado_deveMapear401() {
        ResponseEntity<ErrorResponse> resp = handler.handleNaoAutenticado(new BadCredentialsException("x"));

        assertEquals(HttpStatus.UNAUTHORIZED, resp.getStatusCode());
        assertEquals("NAO_AUTENTICADO", resp.getBody().erro());
    }

    /** Exceção inesperada vira 500 ERRO_INTERNO sem expor detalhes internos ao cliente. */
    @Test
    void excecaoInesperada_deveMapear500SemVazarDetalhes() {
        ResponseEntity<ErrorResponse> resp = handler.handleInesperado(
                new NullPointerException("detalhe interno secreto"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resp.getStatusCode());
        assertEquals(500, resp.getBody().status());
        assertEquals("ERRO_INTERNO", resp.getBody().erro());
        assertEquals("Erro interno inesperado", resp.getBody().mensagem());
        assertFalse(resp.getBody().mensagem().contains("secreto"));
    }

    /** Exceção do Spring que já traz um status (ex.: 405) mantém esse status e não cai no 500 genérico. */
    @Test
    void excecaoDoSpringComStatusProprio_naoViraFallback500() {
        ResponseEntity<ErrorResponse> resp = handler.handleInesperado(
                new HttpRequestMethodNotSupportedException("DELETE", java.util.List.of("GET")));

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, resp.getStatusCode());
        assertEquals(405, resp.getBody().status());
        assertEquals("METODO_NAO_PERMITIDO", resp.getBody().erro());
    }
}
