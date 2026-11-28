package br.edu.upe.sgba.dto;

/**
 * Issue #26 — dados de acesso do novo aluno, no {@code POST /api/alunos}.
 *
 * <p>O papel ({@code FuncaoUsuario}) <b>não</b> faz parte do payload: o aluno
 * sempre nasce com {@code ALUNO}. O e-mail segue a RN01 (domínio {@code @upe.br}).</p>
 */
public record UsuarioCadastroRequest(String nome, String email, String senha) {}
