package br.edu.upe.sgba.support;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.RestTestClient;

import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.repository.UsuarioRepository;

/**
 * Issue #14 — as rotas agora exigem sessão. Este helper cria um usuário de teste direto no
 * repositório (senha em BCrypt), faz login por {@code POST /api/auth/login} e devolve um
 * {@link RestTestClient} que reenvia o cookie {@code SESSION} em todas as chamadas.
 *
 * <p>A troca do header {@code X-Usuario-Id} pelo usuário autenticado é da Issue #16; até lá os
 * testes continuam mandando o header, e a sessão só precisa existir.</p>
 */
public final class AuthTestSupport {

    public static final String SENHA = "senha-de-teste";

    private AuthTestSupport() {}

    /** Cliente já autenticado como GERENCIADOR (o RBAC por rota entra na Issue #16). */
    public static RestTestClient clienteAutenticado(int porta, ApplicationContext ctx) {
        return clienteAutenticado(porta, ctx, FuncaoUsuario.GERENCIADOR);
    }

    public static RestTestClient clienteAutenticado(int porta, ApplicationContext ctx, FuncaoUsuario funcao) {
        String email = criarUsuario(ctx, funcao);
        return clienteAutenticado(porta, email, SENHA);
    }

    public static RestTestClient clienteAutenticado(int porta, String email, String senha) {
        String base = "http://localhost:" + porta;
        RestTestClient anonimo = RestTestClient.bindToServer().baseUrl(base).build();
        String setCookie = anonimo.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class)
                .getResponseHeaders().getFirst("Set-Cookie");
        String cookie = setCookie.substring(0, setCookie.indexOf(';'));
        return RestTestClient.bindToServer().baseUrl(base).defaultHeader("Cookie", cookie).build();
    }

    /** Cria um usuário com a função dada e a {@link #SENHA} padrão; devolve o e-mail. */
    public static String criarUsuario(ApplicationContext ctx, FuncaoUsuario funcao) {
        Usuario u = new Usuario();
        u.setNome("Usuario de teste");
        u.setEmail("auth" + UUID.randomUUID().toString().substring(0, 8) + "@upe.br");
        u.setSenhaHash(ctx.getBean(PasswordEncoder.class).encode(SENHA));
        u.setFuncao(funcao);
        u.setCriadoEm(LocalDateTime.now());
        return ctx.getBean(UsuarioRepository.class).save(u).getEmail();
    }
}
