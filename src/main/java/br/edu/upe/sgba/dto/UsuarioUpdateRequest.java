package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Atualização parcial: todos os campos são opcionais, mas validados quando presentes. */
public record UsuarioUpdateRequest(
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String nome,

        @Email(message = "O e-mail deve ser válido")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres")
        String email,

        @Size(max = 255, message = "A senha deve ter no máximo 255 caracteres")
        String senha) {}
