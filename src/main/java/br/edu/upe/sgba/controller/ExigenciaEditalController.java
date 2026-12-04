package br.edu.upe.sgba.controller;

import jakarta.validation.Valid;
import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import br.edu.upe.sgba.dto.ExigenciaRequest;
import br.edu.upe.sgba.dto.ExigenciaResponse;
import br.edu.upe.sgba.service.ExigenciaEditalService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/editais/{editalId}/exigencias")
@RequiredArgsConstructor
public class ExigenciaEditalController {

    private final ExigenciaEditalService service;

    /** POST: adiciona uma exigência de documento ao edital; responde 201. */
    @PostMapping
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<ExigenciaResponse> criar(@PathVariable Long editalId, @Valid @RequestBody ExigenciaRequest req) {
        ExigenciaResponse criada = service.criar(editalId, req);
        return ResponseEntity.created(
                URI.create("/api/editais/" + editalId + "/exigencias/" + criada.id())).body(criada);
    }

    /** PUT: altera uma exigência de documento do edital. */
    @PutMapping("/{exigenciaId}")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ExigenciaResponse atualizar(@PathVariable Long editalId, @PathVariable Long exigenciaId,
                                       @Valid @RequestBody ExigenciaRequest req) {
        return service.atualizar(editalId, exigenciaId, req);
    }

    /** DELETE: remove uma exigência do edital; responde 204. */
    @DeleteMapping("/{exigenciaId}")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<Void> remover(@PathVariable Long editalId, @PathVariable Long exigenciaId) {
        service.remover(editalId, exigenciaId);
        return ResponseEntity.noContent().build();
    }
}