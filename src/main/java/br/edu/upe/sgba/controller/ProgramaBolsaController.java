package br.edu.upe.sgba.controller;

import jakarta.validation.Valid;
import br.edu.upe.sgba.dto.ProgramaUpsertRequest;
import br.edu.upe.sgba.dto.ProgramaResponse;
import br.edu.upe.sgba.dto.ProgramaCatalogoResponse;
import br.edu.upe.sgba.entity.enums.CategoriaPrograma;
import br.edu.upe.sgba.entity.enums.StatusPrograma;
import br.edu.upe.sgba.service.ProgramaBolsaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.security.access.prepost.PreAuthorize;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/programas")
public class ProgramaBolsaController {

    private final ProgramaBolsaService service;

    /** Construtor: recebe o serviço de programas de bolsa por injeção de dependência. */
    public ProgramaBolsaController(ProgramaBolsaService service) {
        this.service = service;
    }

    /**
     * GET /api/programas: lista os programas para o gerenciador, com filtros opcionais (categoria, texto e status) e paginação.
     */
    @GetMapping
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<Page<ProgramaResponse>> listar(@RequestParam(required = false) CategoriaPrograma categoria, @RequestParam(required = false) String q,
                                                         @RequestParam(required = false) StatusPrograma status,
                                                         @PageableDefault(size = 10, sort = "id") Pageable pageable) {

        return ResponseEntity.ok(service.listarComFiltros(categoria, q, status, pageable));
    }

    /**
     * GET /api/programas/abertos: catálogo de programas com inscrições abertas, visível a aluno, professor e gerenciador.
     */
    @GetMapping("/abertos")
    @PreAuthorize("hasAnyRole('ALUNO','PROFESSOR', 'GERENCIADOR')")
    public ResponseEntity<List<ProgramaCatalogoResponse>> listarAbertos() {

        return ResponseEntity.ok(service.listarAbertos());
    }

    /** GET /api/programas/{id}: devolve os dados de um programa. */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public ResponseEntity<ProgramaResponse> buscar(@PathVariable Long id) {

        return ResponseEntity.ok(service.buscarPorId(id));
    }

    /** POST /api/programas: cadastra um programa (só gerenciador); responde 201. */
    @PostMapping
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<ProgramaResponse> cadastrar(@Valid @RequestBody ProgramaUpsertRequest request) {
        ProgramaResponse response = service.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(response.id()).toUri();

        return ResponseEntity.created(location).body(response);
    }

    /** PUT /api/programas/{id}: atualiza os dados de um programa (só gerenciador). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<ProgramaResponse> atualizar(@PathVariable Long id, @Valid @RequestBody ProgramaUpsertRequest request) {

        return ResponseEntity.ok(service.atualizar(id, request));
    }

    /** POST /api/programas/{id}/encerrar: encerra manualmente o programa (só gerenciador). */
    @PostMapping("/{id}/encerrar")
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<ProgramaResponse> encerrar(@PathVariable Long id) {

        return ResponseEntity.ok(service.encerrar(id));
    }
}
