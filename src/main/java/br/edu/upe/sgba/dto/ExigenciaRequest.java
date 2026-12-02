package br.edu.upe.sgba.dto;

import br.edu.upe.sgba.entity.enums.TipoDocumento;
import jakarta.validation.constraints.NotNull;

public record ExigenciaRequest(
        @NotNull(message = "O tipo de documento é obrigatório")
        TipoDocumento tipoDocumento,

        @NotNull(message = "Informe se o documento é obrigatório")
        Boolean obrigatorio) {}
