package br.edu.upe.sgba.dto;

import br.edu.upe.sgba.entity.enums.StatusValidacaoDocumento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * RF15 — validação do anexo pelo gerenciador; observação obrigatória para
 * INCOMPLETO/VENCIDO (regra condicional — validada no service).
 */
public record DocumentoValidacaoRequest(
        @NotNull(message = "O status de validação é obrigatório")
        StatusValidacaoDocumento statusValidacao,

        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres")
        String observacaoValidacao) {
}
