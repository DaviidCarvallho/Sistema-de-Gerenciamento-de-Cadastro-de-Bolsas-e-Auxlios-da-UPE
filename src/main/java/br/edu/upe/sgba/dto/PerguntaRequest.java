package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PerguntaRequest(
        @NotBlank(message = "O enunciado da pergunta é obrigatório")
        @Size(max = 2000, message = "O enunciado deve ter no máximo 2000 caracteres")
        String enunciado,

        @NotNull(message = "Informe se a pergunta é obrigatória")
        Boolean obrigatoria,

        @NotNull(message = "A ordem de exibição é obrigatória")
        @Min(value = 1, message = "A ordem de exibição deve ser maior ou igual a 1")
        Short ordemExibicao) {}
