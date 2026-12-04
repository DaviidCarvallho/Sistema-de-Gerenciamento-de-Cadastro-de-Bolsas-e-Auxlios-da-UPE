package br.edu.upe.sgba.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import br.edu.upe.sgba.dto.DecisaoRequest;
import br.edu.upe.sgba.dto.DocumentoResponse;
import br.edu.upe.sgba.dto.HistoricoResponse;
import br.edu.upe.sgba.dto.SubmissaoDetalheResponse;
import br.edu.upe.sgba.dto.SubmissaoEnviadaResponse;
import br.edu.upe.sgba.dto.SubmissaoPainelResponse;
import br.edu.upe.sgba.dto.SubmissaoRascunhoRequest;
import br.edu.upe.sgba.dto.SubmissaoUpdateRequest;
import br.edu.upe.sgba.service.DocumentoAnexoService;
import br.edu.upe.sgba.service.SubmissaoService;
import br.edu.upe.sgba.config.security.SgbaUserPrincipal;
import lombok.RequiredArgsConstructor;

/**
 * Endpoints de submissões (RF07/RF11) — usuário corrente obtido
 * pela sessão autenticada; o Service valida existência/função/dono (RN06/§9.2).
 */
@RestController
@RequestMapping("/api/submissoes")
@RequiredArgsConstructor
public class SubmissaoController {

    private final SubmissaoService service;
    private final DocumentoAnexoService documentoService;

    /** POST /api/submissoes: o aluno logado cria um rascunho de candidatura (RN08: uma por edital); responde 201. */
    @PostMapping
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<SubmissaoDetalheResponse> criar(
            @AuthenticationPrincipal SgbaUserPrincipal principal,
            @Valid @RequestBody SubmissaoRascunhoRequest req) {
        SubmissaoDetalheResponse criada = service.criar(principal.getId(), req);
        return ResponseEntity.created(URI.create("/api/submissoes/" + criada.id())).body(criada);
    }

    /** GET /api/submissoes/minhas: lista as candidaturas do aluno logado. */
    @GetMapping("/minhas")
    @PreAuthorize("hasRole('ALUNO')")
    public List<SubmissaoPainelResponse> minhas(
            @AuthenticationPrincipal SgbaUserPrincipal principal)  {
        return service.minhas(principal.getId());
    }

    /** GET /api/submissoes/{id}: detalhe de uma submissão (dono ou gerenciador; outro aluno recebe 404 — RN06). */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ALUNO', 'GERENCIADOR')")
    public SubmissaoDetalheResponse detalhe(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal) {
        return service.detalhe(id, principal.getId());
    }

    /** PUT /api/submissoes/{id}: atualiza o rascunho (título, resumo, plano, orientador e respostas). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ALUNO')")
    public SubmissaoDetalheResponse atualizar(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal,
            @Valid @RequestBody SubmissaoUpdateRequest req) {
        return service.atualizar(id, principal.getId(), req);
    }

    /** Envia o rascunho (RN02/RN05/RN09/RN12) — 200 (o recurso já existe). */
    @PostMapping("/{id}/enviar")
    @PreAuthorize("hasRole('ALUNO')")
    public SubmissaoEnviadaResponse enviar(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal) {
        return service.enviar(id, principal.getId());
    }

    /** Timeline RF12 (append-only), mais recente primeiro. */
    @GetMapping("/{id}/historico")
    @PreAuthorize("hasAnyRole('ALUNO', 'GERENCIADOR')")
    public List<HistoricoResponse> historico(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal) {
        return service.historico(id, principal.getId());
    }

    /** RF16 pelo gerenciador (§9.2) — requer função GERENCIADOR; 409 transição, 400 motivo. */
    @org.springframework.web.bind.annotation.PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public SubmissaoDetalheResponse mudarStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal,
            @Valid @RequestBody DecisaoRequest req) {
        return service.mudarStatus(id, principal.getId(), req);
    }

    // ------------------------------ documentos da submissão (Issue 6) ------------------------------

    /** RF09 — upload multipart: campo 'arquivo' + 'tipoDocumento' (+ descricaoPersonalizada se OUTRO). */
    @PostMapping(path = "/{id}/documentos", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ALUNO', 'GERENCIADOR')")
    public ResponseEntity<DocumentoResponse> anexarDocumento(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal,
            @org.springframework.web.bind.annotation.RequestPart(value = "arquivo", required = false) org.springframework.web.multipart.MultipartFile arquivo,
            @org.springframework.web.bind.annotation.RequestParam("tipoDocumento") String tipoDocumento,
            @org.springframework.web.bind.annotation.RequestParam(value = "descricaoPersonalizada", required = false) String descricaoPersonalizada) {
        DocumentoResponse criado = documentoService.anexar(id, principal.getId(), arquivo, tipoDocumento,
                descricaoPersonalizada);
        return ResponseEntity.created(URI.create("/api/documentos/" + criado.id())).body(criado);
    }

    /** Metadados dos anexos (RF15) — dono OU gerenciador (RN06). */
    @GetMapping("/{id}/documentos")
    @PreAuthorize("hasAnyRole('ALUNO', 'GERENCIADOR')")
    public List<DocumentoResponse> listarDocumentos(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal) {
        return documentoService.listar(id, principal.getId());
    }
}
