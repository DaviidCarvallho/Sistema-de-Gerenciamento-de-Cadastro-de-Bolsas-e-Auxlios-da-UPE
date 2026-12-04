package br.edu.upe.sgba.dto;

import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;

/** Usuário da sessão — resposta de {@code /api/auth/login} e {@code /api/auth/me}. Nunca expõe a senha. */
public record AuthResponse(Long id, String nome, String email, FuncaoUsuario funcao) {

    /** Converte o usuário autenticado no DTO devolvido pelo login (id, nome, e-mail e função). */
    public static AuthResponse from(Usuario u) {
        return new AuthResponse(u.getId(), u.getNome(), u.getEmail(), u.getFuncao());
    }
}
