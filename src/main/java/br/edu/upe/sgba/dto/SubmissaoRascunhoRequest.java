package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo do POST /api/submissoes — cria o rascunho (RN08/RN10). */
public record SubmissaoRascunhoRequest(
        @NotNull(message = "O edital é obrigatório")
        Long editalId,

        @NotBlank(message = "O título do projeto é obrigatório")
        @Size(max = 200, message = "O título do projeto deve ter no máximo 200 caracteres")
        String tituloProjeto,

        @Size(max = 5000, message = "O resumo do projeto deve ter no máximo 5000 caracteres")
        String projetoResumo,

        @Size(max = 5000, message = "O plano de trabalho deve ter no máximo 5000 caracteres")
        String planoTrabalho,

        Long orientadorId) {
}
