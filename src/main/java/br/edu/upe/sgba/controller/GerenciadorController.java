package br.edu.upe.sgba.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import br.edu.upe.sgba.dto.SubmissaoPainelResponse;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;
import br.edu.upe.sgba.service.SubmissaoService;
import lombok.RequiredArgsConstructor;

/**
 * Painel do gerenciador (RF14) — filtros combináveis por status/edital/programa,
 * paginado (D4). Acesso exclusivo ao perfil GERENCIADOR (Issue #16).
 */
@RestController
@RequestMapping("/api/gerenciador")
@RequiredArgsConstructor
public class GerenciadorController {

    private final SubmissaoService service;

    /**
     * GET /api/gerenciador/submissoes: painel paginado de submissões, com filtros por status, edital e programa (RF14).
     */
    @GetMapping("/submissoes")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public Page<SubmissaoPainelResponse> listar(
            @RequestParam(required = false) StatusSubmissao status,
            @RequestParam(required = false) Long editalId,
            @RequestParam(required = false) Long programaId,
            Pageable pageable) {
        return service.listarGerenciador(status, editalId, programaId, pageable);
    }
}
