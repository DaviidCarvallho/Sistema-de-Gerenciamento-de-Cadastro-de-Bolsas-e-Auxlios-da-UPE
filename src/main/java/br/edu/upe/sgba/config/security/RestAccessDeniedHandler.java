package br.edu.upe.sgba.config.security;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import br.edu.upe.sgba.exception.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Usuário autenticado sem o papel exigido → 403 no corpo D2, com {@code erro: PERMISSAO_INSUFICIENTE}. */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    /**
     * Chamado quando o usuário está logado mas o papel não permite o recurso: responde 403 PERMISSAO_INSUFICIENTE.
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        RespostaErroJson.escrever(response,
                new ErrorResponse(403, "PERMISSAO_INSUFICIENTE", "Seu perfil não permite acessar este recurso"));
    }
}
