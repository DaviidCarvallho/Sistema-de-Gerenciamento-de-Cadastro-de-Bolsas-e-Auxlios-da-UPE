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
 * Helper de autenticação para testes de integração.
 * Cria um usuário de teste no repositório com senha em BCrypt,
 * realiza o login e devolve um RestTestClient que reenvia
 * o cookie de sessão em todas as chamadas.
 *
 * A autenticação e a autorização utilizam a sessão do usuário,
 * conforme as Issues #14 e #16.
 */
public final class AuthTestSupport {

    public static final String SENHA = "senha-de-teste";

    /** Construtor privado: a classe só tem métodos estáticos e não deve ser instanciada. */
    private AuthTestSupport() {}

    /** Cliente autenticado com a função GERENCIADOR. */
    public static RestTestClient clienteAutenticado(int porta, ApplicationContext ctx) {
        return clienteAutenticado(porta, ctx, FuncaoUsuario.GERENCIADOR);
    }

    /** Cria um cliente HTTP autenticado: cria o usuário (ou usa o e-mail/senha informados) e faz o login. */
    public static RestTestClient clienteAutenticado(int porta, ApplicationContext ctx, FuncaoUsuario funcao) {
        String email = criarUsuario(ctx, funcao);
        return clienteAutenticado(porta, email, SENHA);
    }

    /** Cria um cliente HTTP autenticado: cria o usuário (ou usa o e-mail/senha informados) e faz o login. */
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

    /** Cliente autenticado como um usuário já existente (busca o e-mail pelo id e faz login). */
    public static RestTestClient clienteComo(int porta, ApplicationContext ctx, Long usuarioId, String senha) {
        String email = ctx.getBean(UsuarioRepository.class).findById(usuarioId).orElseThrow().getEmail();
        return clienteAutenticado(porta, email, senha);
    }

    /** Cria um cliente HTTP sem sessão, para testar as respostas 401 em rotas protegidas. */
    public static RestTestClient clienteAnonimo(int porta) {
        return RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + porta)
                .build();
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
