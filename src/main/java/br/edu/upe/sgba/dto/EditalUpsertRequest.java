package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * programaId é obrigatório no POST e ignorado no PUT (por isso a checagem fica no service).
 * dataPublicacao é opcional (default: hoje).
 */
public record EditalUpsertRequest(
        Long programaId,

        @NotBlank(message = "O número do edital é obrigatório")
        @Size(max = 30, message = "O número do edital deve ter no máximo 30 caracteres")
        String numeroEdital,

        @NotNull(message = "O ano do edital é obrigatório")
        @Min(value = 2000, message = "O ano do edital deve estar entre 2000 e 2100")
        @Max(value = 2100, message = "O ano do edital deve estar entre 2000 e 2100")
        Short ano,

        LocalDate dataPublicacao,

        @NotNull(message = "A data de início das submissões é obrigatória")
        LocalDateTime dataInicioSubmissoes,

        @NotNull(message = "A data de fim das submissões é obrigatória")
        LocalDateTime dataFimSubmissoes) {}
