package br.edu.upe.sgba.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import br.edu.upe.sgba.dto.ProfessorResponse;
import br.edu.upe.sgba.dto.UsuarioCadastroRequest;
import br.edu.upe.sgba.dto.UsuarioCreateRequest;
import br.edu.upe.sgba.dto.UsuarioResponse;
import br.edu.upe.sgba.dto.UsuarioUpdateRequest;
import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.exception.RecursoNaoEncontradoException;
import br.edu.upe.sgba.exception.RegraNegocioException;
import br.edu.upe.sgba.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String DOMINIO = "@upe.br";

    /** Hash válido de uma senha qualquer: gasta o mesmo tempo de BCrypt quando o e-mail não existe. */
    private static final String HASH_FICTICIO =
            "$2a$10$7EqJtq98hPqEX7fNZaFWoOa0bYV2tI9Zf1kPpR0W3yB4m5nVQ1uXK";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    /** Cadastra um usuário não aluno (aluno nasce em POST /api/alunos), validando função e e-mail. */
    @Transactional
    public UsuarioResponse criar(UsuarioCreateRequest req) {
        if (req.funcao() == null) {
            throw Validacao.argumentoInvalido("O campo 'funcao' é obrigatório");
        }
        if (req.funcao() == FuncaoUsuario.ALUNO) {
            // Issue #26: o perfil de aluno nasce em POST /api/alunos (identidade + perfil,
            // uma transação só). Aqui só se criam PROFESSOR e GERENCIADOR.
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "ALUNO_NAO_PERMITIDO_EM_USUARIOS",
                    "Crie o aluno via POST /api/alunos (usuário e perfil em um só payload)");
        }
        return UsuarioResponse.from(criarUsuario(req.nome(), req.senha(), req.email(), req.funcao()));
    }

    /**
     * Issue #26 — identidade do aluno, criada junto com o perfil no
     * {@code POST /api/alunos}. O papel é fixo {@code ALUNO}.
     *
     * <p>Participa da transação do {@code AlunoService}: se o perfil do aluno for
     * inválido, este usuário é desfeito junto.</p>
     */
    @Transactional
    public Usuario criarAluno(UsuarioCadastroRequest dados) {
        return criarUsuario(dados.nome(), dados.senha(), dados.email(), FuncaoUsuario.ALUNO);
    }

    /** Valida nome, senha e e-mail (RN01), impede e-mail duplicado, criptografa a senha e grava o usuário. */
    private Usuario criarUsuario(String nome, String senha, String email, FuncaoUsuario funcao) {
        String nomeValidado = Validacao.obrigatorio(nome, "nome", 150);
        String senhaValidada = Validacao.obrigatorio(senha, "senha", 72);
        String emailValidado = validarEmail(email);               // RN01 → 400
        if (usuarioRepository.existsByEmail(emailValidado)) {
            throw emailDuplicado();                              // → 409
        }

        Usuario u = new Usuario();
        u.setNome(nomeValidado);
        u.setEmail(emailValidado);
        u.setSenhaHash(passwordEncoder.encode(senhaValidada));   // Issue #14: BCrypt
        u.setFuncao(funcao);
        u.setCriadoEm(LocalDateTime.now());
        return usuarioRepository.save(u);
    }

    /**
     * Issue #14 — confere e-mail e senha (BCrypt). Qualquer falha devolve o mesmo
     * 401 {@code CREDENCIAIS_INVALIDAS}, sem revelar se o e-mail existe.
     */
    @Transactional(readOnly = true)
    public Usuario autenticar(String email, String senha) {
        String chave = email == null ? "" : email.trim().toLowerCase();
        Usuario u = usuarioRepository.findByEmail(chave).orElse(null);
        String candidata = senha == null ? "" : senha;
        boolean confere = passwordEncoder.matches(candidata, u == null ? HASH_FICTICIO : u.getSenhaHash());
        if (u == null || !confere) {
            throw new RegraNegocioException(HttpStatus.UNAUTHORIZED, "CREDENCIAIS_INVALIDAS",
                    "E-mail ou senha inválidos");
        }
        return u;
    }

    /**
     * Busca o usuário da sessão pelo e-mail (o nome do principal autenticado); se não existir, responde 401 NAO_AUTENTICADO.
     */
    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO",
                        "Sessão inválida: usuário não encontrado"));
    }

    /** Busca um usuário pelo id ou lança 404. */
    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return UsuarioResponse.from(buscarEntidade(id));
    }

    /**
     * Lista os usuários de uma função (usado para escolher o professor orientador — RN10); lista vazia devolve 200 com [].
     */
    @Transactional(readOnly = true)
    public List<ProfessorResponse> listarPorFuncao(FuncaoUsuario funcao) {
        return usuarioRepository.findByFuncao(funcao).stream().map(ProfessorResponse::from).toList();
    }

    /** Atualiza nome, e-mail e/ou senha do usuário, validando e impedindo e-mail duplicado. */
    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioUpdateRequest req) {
        Usuario u = buscarEntidade(id);
        if (req.nome() != null) {
            u.setNome(Validacao.obrigatorio(req.nome(), "nome", 150));
        }
        if (req.email() != null) {
            String email = validarEmail(req.email());
            if (usuarioRepository.existsByEmailAndIdNot(email, id)) {
                throw emailDuplicado();
            }
            u.setEmail(email);
        }
        if (req.senha() != null) {
            u.setSenhaHash(passwordEncoder.encode(Validacao.obrigatorio(req.senha(), "senha", 72)));
        }
        u.setAtualizadoEm(LocalDateTime.now());
        return UsuarioResponse.from(u);
    }

    /**
     * Garante que o usuário existe (senão 404) e tem uma das funções permitidas (senão 403 PERMISSAO_INSUFICIENTE); devolve o usuário.
     */
    @Transactional(readOnly = true)
    public Usuario exigeFuncao(Long usuarioId, FuncaoUsuario... permitidas) {
        if (usuarioId == null) {
            throw Validacao.argumentoInvalido("Usuário não informado");
        }
        Usuario u = buscarEntidade(usuarioId);
        if (!Arrays.asList(permitidas).contains(u.getFuncao())) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "PERMISSAO_INSUFICIENTE",
                    "A função do usuário não permite esta operação");
        }
        return u;
    }

    /** Busca a entidade Usuario pelo id ou lança 404. */
    Usuario buscarEntidade(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.porId("Usuario", id));
    }

    /** RN01: normaliza o e-mail e exige o domínio institucional @upe.br (senão 400 EMAIL_INSTITUCIONAL_INVALIDO). */
    private String validarEmail(String bruto) {
        String email = Validacao.obrigatorio(bruto, "email", 255).toLowerCase();
        boolean terminaNoDominio = email.endsWith(DOMINIO);
        String local = terminaNoDominio ? email.substring(0, email.length() - DOMINIO.length()) : "";
        if (!terminaNoDominio || local.isEmpty() || local.contains("@") || local.contains(" ")) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "EMAIL_INSTITUCIONAL_INVALIDO",
                    "O e-mail deve terminar em @upe.br");
        }
        return email;
    }

    /** Monta o erro 409 EMAIL_JA_CADASTRADO. */
    private RegraNegocioException emailDuplicado() {
        return new RegraNegocioException("EMAIL_JA_CADASTRADO", "Já existe usuário com este e-mail");
    }
}