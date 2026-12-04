package br.edu.upe.sgba.config.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import br.edu.upe.sgba.exception.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Requisição sem sessão válida → 401 no corpo D2, com {@code erro: NAO_AUTENTICADO}. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /** Chamado quando alguém sem sessão acessa rota protegida: responde 401 NAO_AUTENTICADO. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        RespostaErroJson.escrever(response,
                new ErrorResponse(401, "NAO_AUTENTICADO", "Autenticação necessária: faça login para continuar"));
    }
}
