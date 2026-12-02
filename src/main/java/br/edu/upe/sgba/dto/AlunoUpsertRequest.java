package br.edu.upe.sgba.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.edu.upe.sgba.entity.enums.Genero;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Corpo do {@code POST /api/alunos} e do {@code PUT /api/alunos/{usuarioId}} —
 * Issue #26: o aluno nasce em <b>uma</b> chamada.
 *
 * <p><b>POST</b> — cria a identidade ({@code usuario}: nome, e-mail e senha; o
 * papel é fixo {@code ALUNO}) <b>e</b> o perfil de aluno na mesma transação:
 * se qualquer campo do perfil for inválido, o usuário criado é desfeito
 * (não sobra usuário órfão).</p>
 *
 * <p><b>PUT</b> — atualização parcial do perfil: campos nulos não alteram o
 * valor atual. O bloco {@code usuario} é <b>ignorado</b> neste endpoint (credenciais
 * são de {@code PUT /api/usuarios/{id}}).</p>
 *
 * <p>Campos nulos não alteram o valor atual; o edital não muda no PUT (ignorado).</p>
 */
public record AlunoUpsertRequest(
        @Valid
        UsuarioCadastroRequest usuario, // usado só no POST (criação); no PUT é ignorado

        // Aceita 11 dígitos ou a máscara 000.000.000-00 (o service normaliza). Obrigatório só no POST (service).
        @Pattern(regexp = "\\d{11}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}",
                message = "O CPF deve ter 11 dígitos")
        String cpf,

        @Size(max = 20, message = "O RG deve ter no máximo 20 caracteres")
        String rg,

        LocalDate dataNascimento,

        @Size(max = 50, message = "A nacionalidade deve ter no máximo 50 caracteres")
        String nacionalidade,

        Genero genero,

        @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
        String telefone,

        @Size(max = 20, message = "A matrícula deve ter no máximo 20 caracteres")
        String matricula,

        @Size(max = 100, message = "O curso deve ter no máximo 100 caracteres")
        String curso,

        Short periodoAtual,

        @DecimalMin(value = "0", message = "O CRA deve estar entre 0 e 10")
        @DecimalMax(value = "10", message = "O CRA deve estar entre 0 e 10")
        BigDecimal craAtual,

        @Size(max = 50, message = "A unidade acadêmica deve ter no máximo 50 caracteres")
        String unidadeAcademica,

        @Size(max = 10, message = "O semestre de ingresso deve ter no máximo 10 caracteres")
        String semestreIngresso,

        @Valid
        EnderecoDto endereco) {}
