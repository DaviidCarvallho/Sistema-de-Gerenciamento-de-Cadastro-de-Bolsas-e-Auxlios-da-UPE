package br.edu.upe.sgba.pdf;

/**
 * Resultado do download do formulário (Issue #19): os bytes do PDF e o nome do
 * arquivo para o header {@code Content-Disposition} (ex.: formulario-#2026-0001.pdf).
 */
public record FormularioPdf(String nomeArquivo, byte[] conteudo) {
}
