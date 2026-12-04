package br.edu.upe.sgba.dto;

import java.time.LocalDateTime;

import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;

public record UsuarioResponse(Long id, String nome, String email, FuncaoUsuario funcao,
                              LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
    /** Converte a entidade Usuario no DTO de resposta (sem expor o hash da senha). */
    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getFuncao(),
                u.getCriadoEm(), u.getAtualizadoEm());
    }
}