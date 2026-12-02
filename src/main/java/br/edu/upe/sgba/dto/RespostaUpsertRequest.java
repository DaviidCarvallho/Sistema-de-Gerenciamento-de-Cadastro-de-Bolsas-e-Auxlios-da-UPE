package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Resposta do formulário do edital (RF07.3) — upsert por perguntaId (uk_resposta_unica). */
public record RespostaUpsertRequest(
        @NotNull(message = "A pergunta da resposta é obrigatória")
        Long perguntaId,

        @NotBlank(message = "O texto da resposta é obrigatório")
        @Size(max = 5000, message = "A resposta deve ter no máximo 5000 caracteres")
        String respostaTexto) {
}
