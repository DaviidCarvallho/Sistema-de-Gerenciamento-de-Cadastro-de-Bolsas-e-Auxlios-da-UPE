package br.edu.upe.sgba.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import br.edu.upe.sgba.dto.ProfessorResponse;
import br.edu.upe.sgba.dto.UsuarioCreateRequest;
import br.edu.upe.sgba.dto.UsuarioResponse;
import br.edu.upe.sgba.dto.UsuarioUpdateRequest;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.exception.RegraNegocioException;
import br.edu.upe.sgba.service.UsuarioService;
import lombok.RequiredArgsConstructor;

/**
 * Identidade dos usuários (nome, e-mail, senha, papel) — D1/D2.
 *
 * <p><b>Issue #26:</b> {@code POST} cria apenas {@code PROFESSOR} e
 * {@code GERENCIADOR} (perfis sem tabela própria). {@code funcao=ALUNO} responde
 * <b>400</b> {@code ALUNO_NAO_PERMITIDO_EM_USUARIOS} — o aluno (identidade + perfil)
 * nasce em {@code POST /api/alunos}.</p>
 */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService service;

    /** GET /api/usuarios?funcao=: lista usuários por função (usado para listar professores/orientadores — RN10). */
    @GetMapping
    @PreAuthorize("hasAnyRole('ALUNO', 'PROFESSOR', 'GERENCIADOR')")
    public List<ProfessorResponse> listar(@RequestParam(required = false) FuncaoUsuario funcao) {
        if (funcao == null) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "ARGUMENTO_INVALIDO",
                    "Informe o filtro ?funcao= (ALUNO, PROFESSOR ou GERENCIADOR)");
        }
        return service.listarPorFuncao(funcao);
    }

    /** GET /api/usuarios/{id}: devolve um usuário (o próprio ou o gerenciador). */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('GERENCIADOR') or (#id == principal.id)")
    public UsuarioResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    /** POST /api/usuarios: cadastra um usuário não aluno (só gerenciador); e-mail deve ser @upe.br (RN01). */
    @PostMapping
    @PreAuthorize("hasRole('GERENCIADOR')")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioCreateRequest req) {
        UsuarioResponse criado = service.criar(req);
        return ResponseEntity.created(URI.create("/api/usuarios/" + criado.id())).body(criado);
    }

    /** PUT /api/usuarios/{id}: atualiza nome, e-mail ou senha de um usuário. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GERENCIADOR') or (#id == principal.id)")
    public UsuarioResponse atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioUpdateRequest req) {
        return service.atualizar(id, req);
    }
}