package br.edu.upe.sgba.controller;

import jakarta.validation.Valid;
import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import br.edu.upe.sgba.dto.AlunoResponse;
import br.edu.upe.sgba.dto.AlunoUpsertRequest;
import br.edu.upe.sgba.service.AlunoService;
import lombok.RequiredArgsConstructor;

/**
 * Perfil do aluno — 1:1 com {@code Usuario} via {@code @MapsId} (mesmo id).
 *
 * <p><b>Issue #26:</b> {@code POST /api/alunos} é o <b>único</b> caminho de criação
 * de aluno: cria a identidade (bloco {@code usuario}: nome, e-mail, senha; papel
 * fixo {@code ALUNO}) e o perfil na mesma transação. {@code POST /api/usuarios}
 * não aceita mais {@code funcao=ALUNO}.</p>
 */
@RestController
@RequestMapping("/api/alunos")
@RequiredArgsConstructor
public class AlunoController {

    private final AlunoService service;

    /** GET /api/alunos/{usuarioId}: devolve o perfil do aluno (o próprio aluno ou o gerenciador). */
    @GetMapping("/{usuarioId}")
    @PreAuthorize("hasRole('GERENCIADOR') or (#usuarioId == principal.id)")
    public AlunoResponse buscar(@PathVariable Long usuarioId) {
        return service.buscar(usuarioId);
    }

    /**
     * POST /api/alunos: cria usuário + perfil de aluno em uma chamada (só gerenciador); responde 201 com Location.
     */
    @PostMapping
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<AlunoResponse> criar(@Valid @RequestBody AlunoUpsertRequest req) {
        AlunoResponse criado = service.criar(req);
        return ResponseEntity.created(URI.create("/api/alunos/" + criado.usuarioId())).body(criado);
    }

    /** PUT /api/alunos/{usuarioId}: atualiza o perfil do aluno (campos nulos não alteram o valor atual). */
    @PutMapping("/{usuarioId}")
    @PreAuthorize("hasRole('GERENCIADOR') or (#usuarioId == principal.id)")
    public AlunoResponse atualizar(@PathVariable Long usuarioId, @Valid @RequestBody AlunoUpsertRequest req) {
        return service.atualizar(usuarioId, req);
    }
}