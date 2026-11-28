package br.edu.upe.sgba.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.edu.upe.sgba.entity.enums.Genero;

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
        UsuarioCadastroRequest usuario, // usado só no POST (criação); no PUT é ignorado
        String cpf,
        String rg,
        LocalDate dataNascimento,
        String nacionalidade,
        Genero genero,
        String telefone,
        String matricula,
        String curso,
        Short periodoAtual,
        BigDecimal craAtual,
        String unidadeAcademica,
        String semestreIngresso,
        EnderecoDto endereco) {}
