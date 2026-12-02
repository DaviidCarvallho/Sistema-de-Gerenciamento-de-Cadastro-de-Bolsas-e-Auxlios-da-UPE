package br.edu.upe.sgba.dto;

import br.edu.upe.sgba.entity.enums.CategoriaPrograma;
import br.edu.upe.sgba.entity.enums.StatusPrograma;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Criação/atualização de Programa de Bolsa (RF03). Atualização é completa
 * (contrato do módulo). Presença e tamanho são validados aqui; a janela
 * (limite posterior à abertura) é regra de negócio e fica no Service.
 */
public record ProgramaUpsertRequest(
        @NotBlank(message = "O título do programa é obrigatório")
        @Size(max = 150, message = "O título deve ter no máximo 150 caracteres")
        String titulo,

        @NotNull(message = "A categoria é obrigatória")
        CategoriaPrograma categoria,

        String descricao,

        @NotNull(message = "O valor mensal é obrigatório")
        BigDecimal valorMensal,

        @NotNull(message = "O número de vagas é obrigatório")
        Short vagas,

        @NotBlank(message = "O período letivo é obrigatório")
        @Size(max = 10, message = "O período letivo deve ter no máximo 10 caracteres")
        String periodoLetivo,

        @NotNull(message = "A data de abertura é obrigatória")
        LocalDateTime dataAbertura,

        @NotNull(message = "A data limite é obrigatória")
        LocalDateTime dataLimite,

        @NotNull(message = "O status é obrigatório")
        StatusPrograma status) {
}
