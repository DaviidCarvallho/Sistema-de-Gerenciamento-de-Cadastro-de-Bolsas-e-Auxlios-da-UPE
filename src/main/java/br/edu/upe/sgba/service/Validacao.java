package br.edu.upe.sgba.service;

import org.springframework.http.HttpStatus;

import br.edu.upe.sgba.exception.RegraNegocioException;

final class Validacao {

    /** Construtor privado: a classe só tem métodos estáticos e não deve ser instanciada. */
    private Validacao() {}

    /** Cria o erro 400 ARGUMENTO_INVALIDO com a mensagem informada. */
    static RegraNegocioException argumentoInvalido(String mensagem) {
        return new RegraNegocioException(HttpStatus.BAD_REQUEST, "ARGUMENTO_INVALIDO", mensagem);
    }

    /** Exige texto não vazio e limita o tamanho; devolve o valor sem espaços nas pontas. */
    static String obrigatorio(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw argumentoInvalido("O campo '" + campo + "' é obrigatório");
        }
        return opcional(valor, campo, max);
    }

    /** Aceita nulo; se houver texto, remove os espaços das pontas e limita o tamanho. */
    static String opcional(String valor, String campo, int max) {
        if (valor == null) return null;
        String v = valor.trim();
        if (v.length() > max) {
            throw argumentoInvalido("O campo '" + campo + "' excede " + max + " caracteres");
        }
        return v;
    }
}