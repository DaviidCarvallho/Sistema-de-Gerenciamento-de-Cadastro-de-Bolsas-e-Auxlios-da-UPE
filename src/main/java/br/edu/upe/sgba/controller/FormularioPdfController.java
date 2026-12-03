package br.edu.upe.sgba.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.upe.sgba.config.security.SgbaUserPrincipal;
import br.edu.upe.sgba.pdf.FormularioPdf;
import br.edu.upe.sgba.pdf.FormularioPdfService;
import lombok.RequiredArgsConstructor;

/**
 * Download do formulário de inscrição em PDF (Issue #19 — RF10/RNF05), usado
 * pela Candidatura (Wizard) do aluno e pela Avaliação de Submissão do gerenciador.
 *
 * <p>Controller <b>novo</b> e separado do {@code SubmissaoController} (que é da
 * Issue #16): arquivo exclusivo desta issue, sem conflito de merge. O usuário vem da
 * sessão ({@code @AuthenticationPrincipal}, Issue #16) e a regra de dono/gerenciador
 * (RN06) é aplicada em {@code SubmissaoService.detalhe}; o papel é barrado aqui por
 * {@code @PreAuthorize} (mesmas permissões de {@code GET /api/submissoes/{id}}).
 * Sem sessão a rota é recusada com 401 pelo SecurityConfig.</p>
 */
@RestController
@RequestMapping("/api/submissoes")
@RequiredArgsConstructor
public class FormularioPdfController {

    private final FormularioPdfService service;

    /** PDF gerado sob demanda, em memória — 200 com download anexado. */
    @GetMapping(value = "/{id}/formulario-pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ALUNO', 'GERENCIADOR')")
    public ResponseEntity<byte[]> formularioPdf(
            @PathVariable Long id,
            @AuthenticationPrincipal SgbaUserPrincipal principal) {
        FormularioPdf pdf = service.gerar(id, principal.getId());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + pdf.nomeArquivo() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf.conteudo());
    }
}
