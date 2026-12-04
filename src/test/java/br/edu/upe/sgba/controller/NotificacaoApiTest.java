package br.edu.upe.sgba.controller;

import br.edu.upe.sgba.support.AuthTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class NotificacaoApiTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager tm;

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationContext ctx;

    private RestTestClient rest;

    private final java.util.Map<Long, RestTestClient> clientesPorUsuario = new java.util.HashMap<>();

    /** Sessão do usuário (as contas de teste usam a senha "x"); substitui o antigo header X-Usuario-Id. */
    private RestTestClient clienteComo(Long usuarioId) {
        return clientesPorUsuario.computeIfAbsent(usuarioId,
                id -> AuthTestSupport.clienteComo(porta, ctx, id, "x"));
    }

    /** Roda antes de cada teste: prepara o cliente HTTP (e, quando necessário, o usuário logado). */
    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        clientesPorUsuario.clear();
        rest = AuthTestSupport.clienteAutenticado(porta, ctx);
    }

    /** Issue #26 — aluno em uma chamada só (identidade + perfil); o id é o usuarioId. */
    private Long criarUsuario(String sufixo) {
        String numeros = String.format("%010d",
                Math.abs(java.util.concurrent.ThreadLocalRandom.current().nextLong() % 10_000_000_000L));
        String corpo = rest.post().uri("/api/alunos")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"usuario\":{\"nome\":\"Aluno Teste\",\"email\":\"" + sufixo
                        + "@upe.br\",\"senha\":\"x\"},\"cpf\":\"1" + numeros + "\",\"matricula\":\"2" + numeros
                        + "\",\"curso\":\"Sistemas de Informacao\"}")
                .exchange()
                .expectStatus()
                .isEqualTo(201)
                .returnResult(String.class)
                .getResponseBody();
        Matcher m = Pattern.compile("\"usuarioId\":(\\d+)").matcher(corpo);
        assertTrue(m.find());
        return Long.parseLong(m.group(1));
    }

    /** Caixa de notificações vazia responde 200 com lista vazia. */
    @Test
    void listar_inbox_vazio_retorna200() {
        Long usuarioId = criarUsuario("inbox" + System.nanoTime());
        clienteComo(usuarioId).get().uri("/api/notificacoes")
                                .exchange()
                .expectStatus()
                .isEqualTo(200)
                .expectBody()
                .jsonPath("$")
                .isArray()
                .jsonPath("$")
                .isEmpty();
    }

    /** Listar notificações sem sessão responde 401. */
    @Test
    void semSessao_retorna401() {
        AuthTestSupport.clienteAnonimo(porta).get().uri("/api/notificacoes").exchange().expectStatus().isEqualTo(401)
                .expectBody().jsonPath("$.erro").isEqualTo("NAO_AUTENTICADO");
    }

    /** Marcar como lida uma notificação inexistente responde 404. */
    @Test
    void marcarLida_idInexistente_retorna404() {
        Long usuarioId = criarUsuario("inboxnao" + System.nanoTime());
        clienteComo(usuarioId).patch().uri("/api/notificacoes/999999/lida")
                                .exchange()
                .expectStatus().isEqualTo(404)
                .expectBody()
                .jsonPath("$.erro")
                .isEqualTo("RECURSO_NAO_ENCONTRADO");
    }
}
