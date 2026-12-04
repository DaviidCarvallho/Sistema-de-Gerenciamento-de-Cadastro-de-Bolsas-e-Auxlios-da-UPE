package br.edu.upe.sgba.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

import br.edu.upe.sgba.support.AuthTestSupport;

/**
 * Issue #17 — as credenciais de demonstração do seed (README) de fato fazem login.
 *
 * <p>Sobe o seed ({@code dev}) sobre o H2 do profile {@code test} (o último profile vence a
 * configuração de datasource) em um banco próprio, sem Docker nem PostgreSQL.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:seedlogin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles({"dev", "test"})
class SeedLoginTest {

    @LocalServerPort
    private int porta;

    /** Faz o login via POST /api/auth/login e devolve a resposta para o teste inspecionar. */
    private RestTestClient.ResponseSpec login(String email, String senha) {
        return AuthTestSupport.clienteAnonimo(porta).post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")
                .exchange();
    }

    /** O aluno criado pelo seed entra com a senha documentada no README. */
    @Test
    void alunoDoSeed_logaComSenhaDocumentada() {
        login("aluno@upe.br", "aluno@123").expectStatus().isOk()
                .expectBody().jsonPath("$.funcao").isEqualTo("ALUNO");
    }

    /** O professor criado pelo seed entra com a senha documentada no README. */
    @Test
    void professorDoSeed_logaComSenhaDocumentada() {
        login("professor@upe.br", "professor@123").expectStatus().isOk()
                .expectBody().jsonPath("$.funcao").isEqualTo("PROFESSOR");
    }

    /** O gerenciador criado pelo seed entra com a senha documentada no README. */
    @Test
    void gerenciadorDoSeed_logaComSenhaDocumentada() {
        login("gerenciador@upe.br", "gerenciador@123").expectStatus().isOk()
                .expectBody().jsonPath("$.funcao").isEqualTo("GERENCIADOR");
    }

    /** A senha antiga (placeholder do checkpoint 3) não funciona mais. */
    @Test
    void senhaAntigaDoSeed_naoFuncionaMais() {
        login("aluno@upe.br", "cp3-sem-auth-substituido-no-cp4").expectStatus().isEqualTo(401);
    }
}
