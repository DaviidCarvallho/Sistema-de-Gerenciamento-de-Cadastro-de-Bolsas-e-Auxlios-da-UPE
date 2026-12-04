package br.edu.upe.sgba.controller;

import jakarta.validation.Valid;
import java.net.URI;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;

import br.edu.upe.sgba.dto.ArquivoEditalResponse;
import br.edu.upe.sgba.dto.EditalComFormularioResponse;
import br.edu.upe.sgba.dto.EditalResponse;
import br.edu.upe.sgba.dto.EditalUpsertRequest;
import br.edu.upe.sgba.service.EditalService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/editais")
@RequiredArgsConstructor
public class EditalController {

    private final EditalService service;

    /** GET /api/editais: lista editais com paginação, podendo filtrar por programa. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public Page<EditalResponse> listar(@RequestParam(required = false) Long programaId, Pageable pageable) {
        return service.listar(programaId, pageable);
    }

    /** GET /api/editais/{id}: devolve os dados de um edital. */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public EditalResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    /**
     * GET /api/editais/{id}/formulario: devolve o edital com suas perguntas (ordenadas) e exigências de documentos.
     */
    @GetMapping("/{id}/formulario")
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public EditalComFormularioResponse formulario(@PathVariable Long id) {
        return service.formulario(id);
    }

    /** POST /api/editais: cadastra um edital (só gerenciador); responde 201 com Location. */
    @PostMapping
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<EditalResponse> criar(@Valid @RequestBody EditalUpsertRequest req) {
        EditalResponse criado = service.criar(req);
        return ResponseEntity.created(URI.create("/api/editais/" + criado.id())).body(criado);
    }

    /** PUT /api/editais/{id}: atualiza os dados de um edital (só gerenciador). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public EditalResponse atualizar(@PathVariable Long id, @Valid @RequestBody EditalUpsertRequest req) {
        return service.atualizar(id, req);
    }

    /** POST /api/editais/{id}/arquivo: recebe o PDF do edital (multipart) e guarda no armazenamento. */
    @PostMapping(path = "/{id}/arquivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<ArquivoEditalResponse> enviarArquivo(
            @PathVariable Long id,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        ArquivoEditalResponse r = service.anexarArquivo(id, file);
        return ResponseEntity.created(URI.create("/api/editais/" + id + "/arquivo")).body(r);
    }

    /** GET /api/editais/{id}/arquivo: devolve o PDF do edital para download/visualização. */
    @GetMapping("/{id}/arquivo")
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public ResponseEntity<byte[]> baixarArquivo(@PathVariable Long id) {
        byte[] pdf = service.baixarArquivo(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"edital-" + id + ".pdf\"")
                .body(pdf);
    }
}