package br.edu.upe.sgba.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.support.AuthTestSupport;

/** Issue #16 — critérios de aceite da autorização por função (RNF03). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AutorizacaoApiTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ApplicationContext ctx;

    private RestTestClient aluno;
    private RestTestClient professor;
    private RestTestClient gerenciador;
    private RestTestClient anonimo;

    /** Roda antes de cada teste: prepara o cliente HTTP (e, quando necessário, o usuário logado). */
    @BeforeEach
    void setUp() {
        aluno = AuthTestSupport.clienteAutenticado(porta, ctx, FuncaoUsuario.ALUNO);
        professor = AuthTestSupport.clienteAutenticado(porta, ctx, FuncaoUsuario.PROFESSOR);
        gerenciador = AuthTestSupport.clienteAutenticado(porta, ctx, FuncaoUsuario.GERENCIADOR);
        anonimo = AuthTestSupport.clienteAnonimo(porta);
    }

    /** Painel do gerenciador sem sessão responde 401. */
    @Test
    void painelDoGerenciador_semCookie_retorna401() {
        anonimo.get().uri("/api/gerenciador/submissoes").exchange().expectStatus().isEqualTo(401);
    }

    /** Painel do gerenciador acessado por aluno responde 403 PERMISSAO_INSUFICIENTE. */
    @Test
    void painelDoGerenciador_comAluno_retorna403PermissaoInsuficiente() {
        aluno.get().uri("/api/gerenciador/submissoes").exchange()
                .expectStatus().isEqualTo(403)
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.erro").isEqualTo("PERMISSAO_INSUFICIENTE");
    }

    /** Painel do gerenciador acessado por professor responde 403. */
    @Test
    void painelDoGerenciador_comProfessor_retorna403() {
        professor.get().uri("/api/gerenciador/submissoes").exchange().expectStatus().isEqualTo(403);
    }

    /** Painel do gerenciador acessado por gerenciador responde 200. */
    @Test
    void painelDoGerenciador_comGerenciador_retorna200() {
        gerenciador.get().uri("/api/gerenciador/submissoes").exchange().expectStatus().isOk();
    }

    /** Aluno não pode mudar o status de uma submissão (403). */
    @Test
    void mudarStatus_comAluno_retorna403() {
        aluno.patch().uri("/api/submissoes/1/status").contentType(MediaType.APPLICATION_JSON)
                .body("{\"novoStatus\":\"EM_ANALISE\"}")
                .exchange().expectStatus().isEqualTo(403);
    }

    /** Cadastrar usuário: aluno recebe 403 e gerenciador consegue (201). */
    @Test
    void criarUsuario_comAluno_retorna403_eComGerenciador_retorna201() {
        String corpo = "{\"nome\":\"Prof Teste\",\"email\":\"p%d@upe.br\",\"senha\":\"123456\",\"funcao\":\"PROFESSOR\"}";
        aluno.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(corpo.formatted(System.nanoTime()))
                .exchange().expectStatus().isEqualTo(403);
        gerenciador.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body(corpo.formatted(System.nanoTime()))
                .exchange().expectStatus().isEqualTo(201);
    }

    /** Catálogo de programas abertos: sem sessão 401, com aluno 200. */
    @Test
    void catalogoDeProgramas_semCookie_retorna401_eComAluno_retorna200() {
        anonimo.get().uri("/api/programas/abertos").exchange().expectStatus().isEqualTo(401);
        aluno.get().uri("/api/programas/abertos").exchange().expectStatus().isOk();
    }

    /** Gestão de programas (listar/criar) é negada ao aluno (403). */
    @Test
    void gestaoDeProgramas_comAluno_retorna403() {
        aluno.get().uri("/api/programas").exchange().expectStatus().isEqualTo(403);
    }

    /** A listagem "minhas submissões" é permitida só ao aluno. */
    @Test
    void minhasSubmissoes_soParaAluno() {
        aluno.get().uri("/api/submissoes/minhas").exchange().expectStatus().isOk();
        gerenciador.get().uri("/api/submissoes/minhas").exchange().expectStatus().isEqualTo(403);
    }

    /** O antigo header X-Usuario-Id não autentica ninguém: a identidade vem só da sessão. */
    @Test
    void headerXUsuarioId_eIgnorado() {
        // mesmo "se declarando" gerenciador pelo header, a identidade é a da sessão (aluno)
        aluno.get().uri("/api/gerenciador/submissoes").header("X-Usuario-Id", "1").exchange()
                .expectStatus().isEqualTo(403);
        anonimo.get().uri("/api/gerenciador/submissoes").header("X-Usuario-Id", "1").exchange()
                .expectStatus().isEqualTo(401);
    }
}
