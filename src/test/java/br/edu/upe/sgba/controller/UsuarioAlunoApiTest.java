package br.edu.upe.sgba.controller;

import br.edu.upe.sgba.support.AuthTestSupport;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Issue #26 — criação de aluno em endpoint único.
 *
 * <p>Contrato novo: {@code POST /api/alunos} cria a identidade ({@code usuario}
 * aninhado, papel fixo ALUNO) <b>e</b> o perfil de aluno na mesma transação;
 * {@code POST /api/usuarios} deixa de aceitar {@code funcao=ALUNO}.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class UsuarioAlunoApiTest {

    @LocalServerPort
    private int porta;

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationContext ctx;

    private RestTestClient rest;

    @BeforeEach
    void setUp() {
        rest = AuthTestSupport.clienteAutenticado(porta, ctx);
    }

    private static String emailUnico() {
        return "t" + UUID.randomUUID().toString().substring(0, 8) + "@upe.br";
    }

    private static String numeroUnico(long limite) {
        return String.valueOf(ThreadLocalRandom.current().nextLong(limite / 10, limite));
    }

    private static String jsonUsuario(String email, String funcao) {
        return "{\"nome\":\"Teste\",\"email\":\"" + email + "\",\"senha\":\"123456\",\"funcao\":\"" + funcao + "\"}";
    }

    /** Payload do POST /api/alunos: identidade aninhada + dados do perfil. */
    private static String jsonAluno(String email, String cpf, String matricula) {
        return "{\"usuario\":{\"nome\":\"Aluno Teste\",\"email\":\"" + email + "\",\"senha\":\"123456\"},"
                + "\"cpf\":\"" + cpf + "\",\"matricula\":\"" + matricula + "\","
                + "\"curso\":\"Sistemas de Informacao\",\"craAtual\":8.5,"
                + "\"endereco\":{\"cidade\":\"Recife\",\"uf\":\"PE\"}}";
    }

    private long criarUsuario(String email, String funcao) {
        String corpo = rest.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(email, funcao))
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return idDoCorpo(corpo);
    }

    private static long idDoCorpo(String corpo) {
        // a resposta do usuário traz "id"; a do aluno traz "usuarioId" (@MapsId)
        Matcher m = Pattern.compile("\"(?:id|usuarioId)\":(\\d+)").matcher(corpo);
        assertTrue(m.find(), "id não encontrado no corpo: " + corpo);
        return Long.parseLong(m.group(1));
    }

    // ================= POST /api/usuarios =================

    @Test
    void criarUsuario_comFuncaoProfessor_retorna201ComLocationESemSenha() {
        String email = emailUnico();
        rest.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(email, "PROFESSOR"))
                .exchange()
                .expectStatus().isEqualTo(201)
                .expectHeader().exists("Location")
                .expectBody()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.funcao").isEqualTo("PROFESSOR")
                .jsonPath("$.senha").doesNotExist()
                .jsonPath("$.senhaHash").doesNotExist();
    }

    @Test
    void criarUsuario_comFuncaoGerenciador_retorna201() {
        rest.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(emailUnico(), "GERENCIADOR"))
                .exchange()
                .expectStatus().isEqualTo(201);
    }

    /** Issue #26: o perfil de aluno só nasce via POST /api/alunos. */
    @Test
    void criarUsuario_comFuncaoAluno_retorna400ApontandoParaApiAlunos() {
        RestTestClient.ResponseSpec spec = rest.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(emailUnico(), "ALUNO"))
                .exchange();

        spec.expectStatus().isEqualTo(400);
        spec.expectBody().jsonPath("$.erro").isEqualTo("ALUNO_NAO_PERMITIDO_EM_USUARIOS");

        String corpo = spec.returnResult(String.class).getResponseBody();
        assertTrue(corpo.contains("/api/alunos"), "a mensagem deve apontar para o endpoint do aluno: " + corpo);
    }

    @Test
    void criarUsuario_emailForaDoDominio_retorna400Rn01() {
        rest.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario("fulano@gmail.com", "PROFESSOR"))
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("EMAIL_INSTITUCIONAL_INVALIDO");
    }

    @Test
    void criarUsuario_emailDuplicado_retorna409() {
        String email = emailUnico();
        criarUsuario(email, "PROFESSOR");
        rest.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(email, "PROFESSOR"))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("EMAIL_JA_CADASTRADO");
    }

    @Test
    void criarUsuario_funcaoInvalida_retorna400() {
        rest.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(emailUnico(), "DIRETOR"))
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("ARGUMENTO_INVALIDO");
    }

    @Test
    void buscarUsuarioInexistente_retorna404() {
        rest.get().uri("/api/usuarios/999999")
                .exchange()
                .expectStatus().isEqualTo(404)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("RECURSO_NAO_ENCONTRADO");
    }

    @Test
    void listarProfessores_retornaApenasProfessores() {
        String email = emailUnico();
        criarUsuario(email, "PROFESSOR");
        rest.get().uri("/api/usuarios?funcao=PROFESSOR")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.email=='" + email + "')]").exists();
    }

    // ================= POST /api/alunos =================

    @Test
    void criarAluno_valido_criaUsuarioEPerfilNoMesmoId() {
        String email = emailUnico();
        RestTestClient.ResponseSpec spec = rest.post().uri("/api/alunos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(email, numeroUnico(100_000_000_000L), numeroUnico(100_000_000L)))
                .exchange();

        spec.expectStatus().isEqualTo(201);
        spec.expectHeader().exists("Location");
        spec.expectBody()
                .jsonPath("$.cpf").exists()
                .jsonPath("$.matricula").exists();

        long id = idDoCorpo(spec.returnResult(String.class).getResponseBody());

        // a identidade nasce junto, com o papel ALUNO e o e-mail informado
        rest.get().uri("/api/usuarios/" + id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.funcao").isEqualTo("ALUNO");

        // e o perfil está linked no mesmo id (@MapsId)
        rest.get().uri("/api/alunos/" + id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.usuarioId").isEqualTo(id);
    }

    @Test
    void criarAluno_semDadosDoUsuario_retorna400() {
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body("{\"cpf\":\"" + numeroUnico(100_000_000_000L) + "\",\"matricula\":\""
                        + numeroUnico(100_000_000L) + "\",\"curso\":\"SI\"}")
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("ARGUMENTO_INVALIDO");
    }

    @Test
    void criarAluno_emailForaDoDominio_retorna400Rn01() {
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno("fulano@gmail.com", numeroUnico(100_000_000_000L), numeroUnico(100_000_000L)))
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("EMAIL_INSTITUCIONAL_INVALIDO");
    }

    @Test
    void criarAluno_emailDuplicado_retorna409() {
        String email = emailUnico();
        criarUsuario(email, "PROFESSOR");
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(email, numeroUnico(100_000_000_000L), numeroUnico(100_000_000L)))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("EMAIL_JA_CADASTRADO");
    }

    @Test
    void criarAluno_cpfInvalido_retorna400() {
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(emailUnico(), "123", numeroUnico(100_000_000L)))
                .exchange()
                .expectStatus().isEqualTo(400)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.erro").isEqualTo("VALIDACAO_FALHOU")
                .jsonPath("$.mensagem").value(m -> assertTrue(m.toString().contains("'cpf'"), m.toString()));
        // CPF malformado é barrado pelo @Pattern do DTO (Issue #13); o corpo D2 vem do handler da Issue #15.
    }

    @Test
    void criarAluno_cpfDuplicado_retorna409ENaoDeixaUsuarioOrfao() {
        String cpf = numeroUnico(100_000_000_000L);
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(emailUnico(), cpf, numeroUnico(100_000_000L)))
                .exchange()
                .expectStatus().isEqualTo(201);

        String emailDoSegundo = emailUnico();
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(emailDoSegundo, cpf, numeroUnico(100_000_000L)))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("CPF_JA_CADASTRADO");

        // atomicidade: o usuário do 2º aluno NÃO pode ter sobrado no banco
        // (a criação do usuário e do perfil é uma transação só)
        rest.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(jsonUsuario(emailDoSegundo, "PROFESSOR"))
                .exchange()
                .expectStatus().isEqualTo(201);
    }

    @Test
    void criarAluno_matriculaDuplicada_retorna409() {
        String matricula = numeroUnico(100_000_000L);
        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(emailUnico(), numeroUnico(100_000_000_000L), matricula))
                .exchange()
                .expectStatus().isEqualTo(201);

        rest.post().uri("/api/alunos").contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(emailUnico(), numeroUnico(100_000_000_000L), matricula))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("MATRICULA_JA_CADASTRADA");
    }

    // ================= PUT /api/alunos =================

    @Test
    void atualizarAluno_parcial_atualizaCamposEIgnoraDadosDoUsuario() {
        String email = emailUnico();
        RestTestClient.ResponseSpec spec = rest.post().uri("/api/alunos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonAluno(email, numeroUnico(100_000_000_000L), numeroUnico(100_000_000L)))
                .exchange();
        spec.expectStatus().isEqualTo(201);
        long id = idDoCorpo(spec.returnResult(String.class).getResponseBody());

        rest.put().uri("/api/alunos/" + id).contentType(MediaType.APPLICATION_JSON)
                .body("{\"craAtual\":8.0,\"usuario\":{\"nome\":\"Outro\",\"email\":\"outro@upe.br\",\"senha\":\"999\"}}")
                .exchange()
                .expectStatus().isEqualTo(200)
                .expectBody()
                .jsonPath("$.craAtual").isEqualTo(8.0);

        // o bloco 'usuario' é ignorado no PUT — credenciais são de PUT /api/usuarios
        rest.get().uri("/api/usuarios/" + id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.nome").isEqualTo("Aluno Teste");
    }

    @Test
    void buscarAlunoInexistente_retorna404() {
        rest.get().uri("/api/alunos/999999")
                .exchange()
                .expectStatus().isEqualTo(404);
    }
}
