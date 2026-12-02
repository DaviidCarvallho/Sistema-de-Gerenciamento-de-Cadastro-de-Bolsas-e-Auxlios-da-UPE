package br.edu.upe.sgba.dto;

import jakarta.validation.constraints.Size;

/** UF e CEP são normalizados e validados no service (aceitam máscara/caixa variada). */
public record EnderecoDto(
        @Size(max = 150, message = "O logradouro deve ter no máximo 150 caracteres")
        String logradouro,
        @Size(max = 20, message = "O número deve ter no máximo 20 caracteres")
        String numero,
        @Size(max = 100, message = "O complemento deve ter no máximo 100 caracteres")
        String complemento,
        @Size(max = 100, message = "O bairro deve ter no máximo 100 caracteres")
        String bairro,
        @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres")
        String cidade,
        String uf,
        String cep) {}
