package br.edu.upe.sgba.dto;

/** Corpo do {@code POST /api/auth/login}. Campos ausentes/vazios resultam em 401 CREDENCIAIS_INVALIDAS. */
public record AuthRequest(String email, String senha) {}
