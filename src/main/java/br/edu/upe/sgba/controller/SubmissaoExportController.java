package br.edu.upe.sgba.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.edu.upe.sgba.csv.SubmissaoCsvService;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;
import lombok.RequiredArgsConstructor;

/**
 * Exportação CSV das submissões (Issue #20 — RF18), diferencial do DRS; alimenta
 * o botão da tela Relatorios do gerenciador (Issue #23 integra).
 *
 * <p>Controller <b>novo</b> e separado do {@code GerenciadorController} (que é
 * da Issue #16): arquivo exclusivo desta issue, sem conflito de merge. A rota
 * {@code /submissoes/exportar-csv} (caminho literal) não colide com
 * {@code /submissoes} nem com um eventual {@code /{id}}.</p>
 *
 * <p>Acesso: apenas {@code ROLE_GERENCIADOR} — verificado pela <b>sessão</b>
 * ({@code @PreAuthorize}; sem sessão → 401 pelo SecurityConfig, sessão de
 * aluno/professor → 403 {@code PERMISSAO_INSUFICIENTE}). O RBAC generalizado por
 * rota continua sendo da Issue #16; este endpoint já nasce no formato final e
 * independe do header {@code X-Usuario-Id} (a exportação não usa identidade do
 * usuário — só os filtros).</p>
 */
@RestController
@RequestMapping("/api/gerenciador")
@RequiredArgsConstructor
public class SubmissaoExportController {

    private final SubmissaoCsvService service;

    /** CSV gerado sob demanda, em memória — 200 com download anexado. */
    @PreAuthorize("hasRole('GERENCIADOR')")
    @GetMapping(value = "/submissoes/exportar-csv", produces = "text/csv")
    public ResponseEntity<byte[]> exportarCsv(
            @RequestParam(required = false) StatusSubmissao status,
            @RequestParam(required = false) Long editalId,
            @RequestParam(required = false) Long programaId,
            // 'q' (busca por nome/protocolo) é aceito e IGNORADO nesta versão: o painel
            // RF14 de hoje não tem busca e alterar a query 'filtrar' é proibido pela
            // Issue #20 (mesma query, sem divergência). Quando o painel ganhar busca,
            // o export passa a filtrar junto — o front não precisa mudar nada.
            @RequestParam(required = false) String q) {
        byte[] csv = service.exportar(status, editalId, programaId);
        String nomeArquivo = "submissoes-"
                + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nomeArquivo + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }
}
