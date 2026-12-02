package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Issue #26 — dados de acesso do novo aluno, no {@code POST /api/alunos}.
 *
 * <p>O papel ({@code FuncaoUsuario}) <b>não</b> faz parte do payload: o aluno
 * sempre nasce com {@code ALUNO}. O e-mail segue a RN01 (domínio {@code @upe.br}).</p>
 */
public record UsuarioCadastroRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "O e-mail deve ser válido")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        @Size(max = 255, message = "A senha deve ter no máximo 255 caracteres")
        String senha) {}
