package br.edu.upe.sgba.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.support.AuthTestSupport;

/**
 * Issue #15 — o corpo de erro é sempre {@code {status, erro, mensagem}}, também nos casos que
 * antes caíam no corpo padrão do Spring (multipart, Content-Type, verbo, parâmetro, tamanho).
 */
// Limite de multipart reduzido só neste teste: o mecanismo é o mesmo do limite de 10 MB/5 MB,
// sem precisar transmitir 12 MB (o Tomcat derruba a conexão no meio do envio e o cliente de teste falha).
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.servlet.multipart.max-file-size=1KB",
        "spring.servlet.multipart.max-request-size=2KB"})
@ActiveProfiles("test")
class ErroApiTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ApplicationContext ctx;

    private RestTestClient rest;

    /** Roda antes de cada teste: prepara o cliente HTTP (e, quando necessário, o usuário logado). */
    @BeforeEach
    void setUp() {
        rest = AuthTestSupport.clienteAutenticado(porta, ctx);
    }

    /** Monta o corpo multipart (parte de arquivo + tipo do documento) usado nos testes de upload. */
    private MultiValueMap<String, Object> multipart(String nomeParte, byte[] conteudo, String tipoDocumento) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        if (conteudo != null) {
            HttpHeaders c = new HttpHeaders();
            c.setContentType(MediaType.APPLICATION_PDF);
            partes.add(nomeParte, new HttpEntity<>(new ByteArrayResource(conteudo) {
                @Override
                public String getFilename() {
                    return "arquivo.pdf";
                }
            }, c));
        }
        if (tipoDocumento != null) {
            partes.add("tipoDocumento", tipoDocumento);
        }
        return partes;
    }

    /** Upload de documento sem o tipo responde 400 no formato de erro padrão. */
    @Test
    void documentoSemTipoDocumento_retorna400NoFormatoD2() {
        rest.post().uri("/api/submissoes/1/documentos")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipart("arquivo", new byte[] {1, 2, 3}, null))
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.erro").isNotEmpty()
                .jsonPath("$.mensagem").isNotEmpty();
    }

    /** Arquivo acima do limite do multipart responde 400 ARQUIVO_MUITO_GRANDE. */
    @Test
    void uploadAcimaDoLimite_retorna400ArquivoMuitoGrande() {
        byte[] grande = new byte[8 * 1024];
        rest.post().uri("/api/editais/1/arquivo")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipart("file", grande, null))
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.erro").isEqualTo("ARQUIVO_MUITO_GRANDE");
    }

    /** Enviar text/plain num endpoint JSON responde 415 no formato padrão. */
    @Test
    void contentTypeTextPlainEmEndpointJson_retorna415NoFormatoD2() {
        rest.post().uri("/api/usuarios")
                .contentType(MediaType.TEXT_PLAIN)
                .body("isto não é json")
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody()
                .jsonPath("$.status").isEqualTo(415)
                .jsonPath("$.erro").isEqualTo("MEDIA_TYPE_NAO_SUPORTADO")
                .jsonPath("$.mensagem").isNotEmpty();
    }

    /** Usar o verbo HTTP errado numa rota existente responde 405 no formato padrão. */
    @Test
    void verboErrado_retorna405NoFormatoD2() {
        rest.delete().uri("/api/auth/me")
                .exchange()
                .expectStatus().isEqualTo(405)
                .expectBody()
                .jsonPath("$.status").isEqualTo(405)
                .jsonPath("$.erro").isEqualTo("METODO_NAO_PERMITIDO");
    }

    /** Rota que não existe continua respondendo 404. */
    @Test
    void rotaInexistente_continua404() {
        rest.get().uri("/api/inexistente").exchange().expectStatus().isEqualTo(404);
    }
    /** Cadastro de usuário com e-mail fora de @upe.br responde 400 (RN01). */
    @Test
    void cadastroUsuario_emailForaDoDominioUpe_retorna400() {
        rest.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "nome": "Usuario Teste",
                      "email": "usuario@gmail.com",
                      "senha": "senha123",
                      "funcao": "PROFESSOR"
                    }
                    """)
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.erro").isEqualTo("EMAIL_INSTITUCIONAL_INVALIDO");
    }

    /** Criar submissão sem informar o edital responde 400 (validação do DTO). */
    @Test
    void submissao_semEditalId_retorna400() {
        AuthTestSupport.clienteAutenticado(porta, ctx, FuncaoUsuario.ALUNO).post().uri("/api/submissoes")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "editalId": null,
                      "tituloProjeto": "Projeto de teste",
                      "projetoResumo": "Resumo",
                      "planoTrabalho": "Plano"
                    }
                    """)
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.erro").isEqualTo("VALIDACAO_FALHOU");
    }

}
