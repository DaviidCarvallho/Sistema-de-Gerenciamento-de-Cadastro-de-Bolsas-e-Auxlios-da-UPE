package br.edu.upe.sgba.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

import br.edu.upe.sgba.config.security.RestAccessDeniedHandler;
import br.edu.upe.sgba.config.security.RestAuthenticationEntryPoint;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;

/**
 * Issue #14 — autenticação por sessão (cookie) + RBAC (RNF03).
 *
 * <p>O login é um endpoint JSON próprio ({@code POST /api/auth/login}); form login e HTTP Basic
 * ficam desligados. Os papéis são {@code ROLE_ALUNO}, {@code ROLE_PROFESSOR} e
 * {@code ROLE_GERENCIADOR}; {@link EnableMethodSecurity} habilita o {@code @PreAuthorize}
 * que a Issue #16 vai aplicar nas rotas.</p>
 *
 * <p><b>CSRF desligado — simplificação deliberada (decisão do time, 2026-11-28).</b> O front usa o
 * proxy do Vite ({@code /api} → {@code localhost:8080}), então front e back são <i>same-origin</i> e
 * o cookie de sessão sai com {@code SameSite=Lax} (ver {@code application.properties}), o que já
 * impede o envio do cookie num POST vindo de outro site. Em produção, com o front em outro domínio,
 * ligaríamos CSRF ({@code CookieCsrfTokenRepository} + header {@code X-XSRF-TOKEN} no front).</p>
 *
 * <p>CORS não é configurado aqui: com o proxy do Vite ele nem é exercitado.</p>
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final RestAuthenticationEntryPoint entryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    /**
     * Define as regras de segurança da API: sessão com cookie, login/logout públicos, demais rotas exigem
     * autenticação, e respostas 401/403 no formato JSON padrão.
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .csrf(AbstractHttpConfigurer::disable)   // ver Javadoc da classe
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()   // corpo de erro do /error
                        .requestMatchers("/api/auth/login", "/api/auth/logout", "/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .logout(l -> l
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.OK)));
        return http.build();
    }

    /** Fornece o codificador de senhas BCrypt usado no cadastro e na conferência do login. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
