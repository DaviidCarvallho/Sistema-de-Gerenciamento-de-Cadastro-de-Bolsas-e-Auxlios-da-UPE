package br.edu.upe.sgba.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

import br.edu.upe.sgba.config.security.SgbaUserDetailsService;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.support.AuthTestSupport;

/** Issue #14 — critérios de aceite de autenticação por sessão e RBAC (infraestrutura). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthApiTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ApplicationContext ctx;

    @Autowired
    private SgbaUserDetailsService userDetailsService;

    private RestTestClient anonimo;

    /** Roda antes de cada teste: prepara o cliente HTTP (e, quando necessário, o usuário logado). */
    @BeforeEach
    void setUp() {
        anonimo = RestTestClient.bindToServer().baseUrl("http://localhost:" + porta).build();
    }

    /** Faz o login via POST /api/auth/login e devolve a resposta para o teste inspecionar. */
    private RestTestClient.ResponseSpec login(String email, String senha) {
        return anonimo.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .body("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")
                .exchange();
    }

    /** Login com e-mail e senha corretos responde 200, devolve os dados do usuário e cria o cookie de sessão. */
    @Test
    void login_credenciaisCorretas_retorna200ComCookieEUsuario() {
        String email = AuthTestSupport.criarUsuario(ctx, FuncaoUsuario.ALUNO);

        RestTestClient.ResponseSpec resp = login(email, AuthTestSupport.SENHA);

        resp.expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isNotEmpty()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.funcao").isEqualTo("ALUNO")
                .jsonPath("$.senha").doesNotExist()
                .jsonPath("$.senhaHash").doesNotExist();
    }

    /** O cookie de sessão sai com HttpOnly e SameSite=Lax (o JavaScript não consegue lê-lo). */
    @Test
    void login_cookieDeSessaoEHttpOnlyESameSiteLax() {
        String email = AuthTestSupport.criarUsuario(ctx, FuncaoUsuario.PROFESSOR);

        String setCookie = login(email, AuthTestSupport.SENHA)
                .expectStatus().isOk()
                .returnResult(String.class).getResponseHeaders().getFirst("Set-Cookie");

        assertTrue(setCookie.startsWith("SESSION="), setCookie);
        assertTrue(setCookie.contains("HttpOnly"), setCookie);
        assertTrue(setCookie.toLowerCase().contains("samesite=lax"), setCookie);
    }

    /** Senha errada responde 401 CREDENCIAIS_INVALIDAS no formato de erro padrão. */
    @Test
    void login_senhaErrada_retorna401NoFormatoD2() {
        String email = AuthTestSupport.criarUsuario(ctx, FuncaoUsuario.ALUNO);

        login(email, "senha-errada")
                .expectStatus().isEqualTo(401)
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.erro").isEqualTo("CREDENCIAIS_INVALIDAS")
                .jsonPath("$.mensagem").isEqualTo("E-mail ou senha inválidos");
    }

    /** E-mail inexistente recebe a mesma mensagem genérica da senha errada (não revela se o e-mail existe). */
    @Test
    void login_emailInexistente_retornaMesmaMensagemGenerica() {
        login("ninguem@upe.br", "qualquer")
                .expectStatus().isEqualTo(401)
                .expectBody()
                .jsonPath("$.erro").isEqualTo("CREDENCIAIS_INVALIDAS")
                .jsonPath("$.mensagem").isEqualTo("E-mail ou senha inválidos");
    }

    /** Login com corpo vazio responde 401, e não 500. */
    @Test
    void login_corpoVazio_retorna401EnaoErro500() {
        anonimo.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON).body("{}")
                .exchange()
                .expectStatus().isEqualTo(401)
                .expectBody().jsonPath("$.erro").isEqualTo("CREDENCIAIS_INVALIDAS");
    }

    /** GET /api/auth/me sem sessão responde 401 NAO_AUTENTICADO. */
    @Test
    void me_semCookie_retorna401NaoAutenticado() {
        anonimo.get().uri("/api/auth/me")
                .exchange()
                .expectStatus().isEqualTo(401)
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.erro").isEqualTo("NAO_AUTENTICADO")
                .jsonPath("$.mensagem").isNotEmpty();
    }

    /** GET /api/auth/me com sessão válida devolve o usuário logado. */
    @Test
    void me_comCookie_retorna200ComUsuarioDaSessao() {
        String email = AuthTestSupport.criarUsuario(ctx, FuncaoUsuario.GERENCIADOR);
        RestTestClient logado = AuthTestSupport.clienteAutenticado(porta, email, AuthTestSupport.SENHA);

        logado.get().uri("/api/auth/me")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.funcao").isEqualTo("GERENCIADOR");
    }

    /** Rota protegida acessada sem sessão responde 401. */
    @Test
    void rotaProtegida_semSessao_retorna401() {
        anonimo.post().uri("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .body("{\"nome\":\"X\",\"email\":\"x@upe.br\",\"senha\":\"123456\",\"funcao\":\"PROFESSOR\"}")
                .exchange()
                .expectStatus().isEqualTo(401)
                .expectBody().jsonPath("$.erro").isEqualTo("NAO_AUTENTICADO");
    }

    /** Logout responde 200 e invalida a sessão: o cookie antigo deixa de funcionar. */
    @Test
    void logout_retorna200EInvalidaASessao() {
        String email = AuthTestSupport.criarUsuario(ctx, FuncaoUsuario.ALUNO);
        RestTestClient logado = AuthTestSupport.clienteAutenticado(porta, email, AuthTestSupport.SENHA);

        logado.post().uri("/api/auth/logout").exchange().expectStatus().isOk();

        logado.get().uri("/api/auth/me").exchange().expectStatus().isEqualTo(401);
    }

    /** A função do usuário (ALUNO/PROFESSOR/GERENCIADOR) vira a authority ROLE_<função> no Spring Security. */
    @Test
    void authorities_mapeiamFuncaoParaRole() {
        for (FuncaoUsuario f : FuncaoUsuario.values()) {
            String email = AuthTestSupport.criarUsuario(ctx, f);
            UserDetails ud = userDetailsService.loadUserByUsername(email);
            List<String> roles = ud.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
            assertEquals(List.of("ROLE_" + f.name()), roles);
        }
    }

    /** A senha é gravada no banco como hash BCrypt, nunca em texto puro. */
    @Test
    void senhaNoBanco_ficaEmHashBCrypt() {
        String email = AuthTestSupport.criarUsuario(ctx, FuncaoUsuario.ALUNO);
        String hash = userDetailsService.loadUserByUsername(email).getPassword();
        assertTrue(hash.startsWith("$2"), "senha deve estar em BCrypt: " + hash);
    }
}
