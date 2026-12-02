package br.edu.upe.sgba.dto;

import br.edu.upe.sgba.entity.enums.StatusSubmissao;
import jakarta.validation.constraints.NotNull;

/**
 * Corpo do PATCH /api/submissoes/{id}/status (RF16 pelo gerenciador).
 * RN04: motivo é obrigatório quando novoStatus ∈ {PENDENTE_DOCUMENTOS, INDEFERIDA}
 * (regra condicional — validada no service).
 */
public record DecisaoRequest(
        @NotNull(message = "O novo status é obrigatório")
        StatusSubmissao novoStatus,

        String motivo) {
}
