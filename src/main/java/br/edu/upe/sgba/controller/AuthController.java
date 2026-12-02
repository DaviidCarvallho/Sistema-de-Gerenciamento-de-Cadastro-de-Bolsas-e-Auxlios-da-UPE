package br.edu.upe.sgba.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.upe.sgba.config.security.SgbaUserDetailsService;
import br.edu.upe.sgba.dto.AuthRequest;
import br.edu.upe.sgba.dto.AuthResponse;
import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Issue #14 — login/logout/me por sessão (cookie {@code SESSION}).
 * O logout é tratado pelo filtro do Spring Security (ver {@code SecurityConfig}).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;
    private final SgbaUserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    /** 200 + {@code Set-Cookie: SESSION=...} e o usuário; 401 {@code CREDENCIAIS_INVALIDAS} se não bater. */
    @PostMapping("/login")
    public AuthResponse login(@RequestBody AuthRequest req,
                              HttpServletRequest request, HttpServletResponse response) {
        Usuario usuario = usuarioService.autenticar(req.email(), req.senha());

        UserDetails principal = userDetailsService.loadUserByUsername(usuario.getEmail());
        Authentication autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacao);
        SecurityContextHolder.setContext(contexto);

        if (request.getSession(false) != null) {
            request.changeSessionId();   // evita session fixation
        }
        request.getSession(true);
        securityContextRepository.saveContext(contexto, request, response);
        return AuthResponse.from(usuario);
    }

    /** Usuário da sessão atual (401 sem sessão — barrado pelo filtro de segurança). */
    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me(Authentication autenticacao) {
        return ResponseEntity.ok(AuthResponse.from(usuarioService.buscarPorEmail(autenticacao.getName())));
    }
}
