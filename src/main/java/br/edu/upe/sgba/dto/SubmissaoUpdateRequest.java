package br.edu.upe.sgba.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corpo do PUT /api/submissoes/{id} — atualiza os dados do rascunho + respostas[]
 * (upsert) + termoAceite (RN03: só RASCUNHO). Campos nulos não alteram o valor atual;
 * o edital não muda no PUT (ignorado).
 */
public record SubmissaoUpdateRequest(
        @Size(max = 200, message = "O título do projeto deve ter no máximo 200 caracteres")
        String tituloProjeto,

        @Size(max = 5000, message = "O resumo do projeto deve ter no máximo 5000 caracteres")
        String projetoResumo,

        @Size(max = 5000, message = "O plano de trabalho deve ter no máximo 5000 caracteres")
        String planoTrabalho,

        Long orientadorId,

        @Valid
        List<RespostaUpsertRequest> respostas,

        Boolean termoAceite) {
}
