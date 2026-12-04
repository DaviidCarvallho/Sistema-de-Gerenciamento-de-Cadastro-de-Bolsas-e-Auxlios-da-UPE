package br.edu.upe.sgba.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import br.edu.upe.sgba.dto.NotificacaoResponse;
import br.edu.upe.sgba.service.NotificacaoService;
import br.edu.upe.sgba.config.security.SgbaUserPrincipal;
import lombok.RequiredArgsConstructor;

/**
 * Inbox de notificações (RF17) — o destinatário é identificado
 * pelo usuário autenticado na sessão.
 */
@RestController
@RequestMapping("/api/notificacoes")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificacaoService service;

    /** GET /api/notificacoes: lista as notificações do usuário logado, opcionalmente só as não lidas. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public List<NotificacaoResponse> listar(
            @AuthenticationPrincipal SgbaUserPrincipal principal,
            @RequestParam(required = false) Boolean somenteNaoLidas) {
        return service.listar(principal.getId(), Boolean.TRUE.equals(somenteNaoLidas));
    }

    /** Marca como lida — 200 + body atualizado (padrão da Issue 6); idempotente. */
    @PatchMapping("/{id}/lida")
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public ResponseEntity<NotificacaoResponse> marcarLida(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal) {
        return ResponseEntity.ok(service.marcarLida(id, principal.getId()));
    }
}
