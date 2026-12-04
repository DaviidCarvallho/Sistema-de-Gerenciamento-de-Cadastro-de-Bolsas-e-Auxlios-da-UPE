package br.edu.upe.sgba.config.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;

import br.edu.upe.sgba.exception.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;

/** Escreve o corpo de erro D2 {@code {status, erro, mensagem}} direto na resposta do filtro de segurança. */
final class RespostaErroJson {

    /** Construtor privado: a classe só tem métodos estáticos e não deve ser instanciada. */
    private RespostaErroJson() {}

    /**
     * Escreve na resposta HTTP o corpo de erro padrão {status, erro, mensagem} em JSON (usado pelos handlers de 401/403).
     */
    static void escrever(HttpServletResponse response, ErrorResponse erro) throws IOException {
        response.setStatus(erro.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"status\":" + erro.status()
                + ",\"erro\":\"" + escapar(erro.erro())
                + "\",\"mensagem\":\"" + escapar(erro.mensagem()) + "\"}");
    }

    /** Escapa barras e aspas para o texto poder ser colocado com segurança dentro do JSON. */
    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
