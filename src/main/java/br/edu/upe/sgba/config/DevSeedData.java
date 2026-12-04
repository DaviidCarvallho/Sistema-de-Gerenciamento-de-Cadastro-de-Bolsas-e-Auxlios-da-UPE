
package br.edu.upe.sgba.config;

import br.edu.upe.sgba.entity.Aluno;
import br.edu.upe.sgba.entity.Edital;
import br.edu.upe.sgba.entity.ExigenciaEdital;
import br.edu.upe.sgba.entity.PerguntaEdital;
import br.edu.upe.sgba.entity.ProgramaBolsa;
import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.CategoriaPrograma;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.entity.enums.Genero;
import br.edu.upe.sgba.entity.enums.StatusPrograma;
import br.edu.upe.sgba.entity.enums.TipoDocumento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Seed de desenvolvimento (Issue 1 — Checkpoint 3).
 *
 * <p>Ativo <b>somente no profile {@code dev}</b>. Executa uma vez: se já houver
 * usuários no banco, registra no log e não insere nada (idempotente).</p>
 *
 * <p><b>Contrato público do seed (Issues 2–6 usam estes dados em suas demos —
 * não mudar sem avisar no PR):</b></p>
 * <ul>
 *   <li>Usuários: {@code aluno@upe.br} (ALUNO), {@code professor@upe.br}
 *       (PROFESSOR) e {@code gerenciador@upe.br} (GERENCIADOR) —
 *       autenticação por sessão (Issue #14) e autorização por função (Issue #16).
 *       Senhas de demonstração (gravadas em BCrypt, Issue #17): {@code aluno@123},
 *       {@code professor@123} e {@code gerenciador@123};</li>
 *   <li>Perfil Aluno completo ligado a {@code aluno@upe.br} (CPF/matrícula
 *       fictícias, curso/CRA/endereço preenchidos — RN09 tem snapshot confiável);</li>
 *   <li>1 {@link ProgramaBolsa} (janela aberta — aparece em
 *       {@code GET /api/programas/abertos} da Issue 3) + 4 editais:
 *       <ul>
 *         <li><b>Edital A</b> — 08/2026 — janela ABERTA, 2 perguntas (1
 *             obrigatória) e 2 exigências OPCIONAIS → fluxo feliz da Issue 5
 *             (envio possível sem documentos);</li>
 *         <li><b>Edital B</b> — 09/2026 — janela ABERTA, 1 pergunta obrigatória
 *             e 2 exigências OBRIGATÓRIAS → Issue 6 demonstra RN12 (envio
 *             incompleto → com docs → envio OK);</li>
 *         <li><b>Edital C</b> — 07/2025 — janela ENCERRADA (datas no passado)
 *             → Issue 5 demonstra RN05 (409 {@code FORA_DO_PRAZO});</li>
 *         <li><b>Edital D</b> — 10/2026 — janela ABERTA, sem perguntas/exigências
 *             → infraestrutura do módulo Editais da Issue 4 (criação de
 *             perguntas/exigências e duplicata 409 de {@code numero_edital+ano}).</li>
 *       </ul></li>
 *   <li><b>Um programa + um edital por modalidade</b> (janela ABERTA, 1–2
 *       perguntas, exigências OPCIONAIS): Monitoria (11/2026), Extensão
 *       (12/2026), Auxílio Permanência (13/2026) e Apoio a Pesquisa (14/2026) —
 *       cobre o catálogo do aluno nas cinco categorias de
 *       {@link CategoriaPrograma} com fluxo ponta a ponta sem anexos.</li>
 * </ul>
 *
 * <p>Persistência direta via {@link EntityManager} para não acoplar a Issue 1
 * aos repositórios de negócio que pertencem às Issues 2–4 (C2) — o seed é o
 * único dono deste arquivo e evita conflitos de merge entre os PRs paralelos.</p>
 */
@Component
@Profile("dev")
public class DevSeedData implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedData.class);

    private static final BCryptPasswordEncoder PASSWORD_ENCODER =
            new BCryptPasswordEncoder();

    @PersistenceContext
    private EntityManager em;

    /**
     * Executa o seed de desenvolvimento ao subir a aplicação (profile dev): se o banco ainda estiver vazio, cria
     * usuários, aluno, programa, editais, perguntas e exigências de demonstração; se já houver dados, não faz nada.
     */
    @Override
    @Transactional
    public void run(String... args) {
        if (count(Usuario.class) > 0) {
            log.info("[DevSeedData] Seed já aplicado neste banco — nada a inserir. "
                    + "Para recarregar: docker compose down -v && docker compose up -d (volumes zerados).");
            return;
        }

        log.info("[DevSeedData] Aplicando seed de desenvolvimento (profile dev)...");

        Usuario aluno = persistirUsuario(
                "Maria da Silva", "aluno@upe.br", "aluno@123", FuncaoUsuario.ALUNO);

        Usuario professor = persistirUsuario(
                "Marcos Peres", "professor@upe.br", "professor@123", FuncaoUsuario.PROFESSOR);

        Usuario gerenciador = persistirUsuario(
                "Gerente Gestor", "gerenciador@upe.br", "gerenciador@123", FuncaoUsuario.GERENCIADOR);

        Aluno perfilAluno = persistirPerfilAluno(aluno);
        ProgramaBolsa programa = persistirPrograma();

        Edital editalA = persistirEditalA(programa);
        Edital editalB = persistirEditalB(programa);
        Edital editalC = persistirEditalC(programa);
        Edital editalD = persistirEditalD(programa);

        persistirPerguntas(editalA, editalB);
        persistirExigencias(editalA, editalB);

        // ---------------- um edital por modalidade (janelas dinâmicas abertas) ----------------
        // Cobertura completa do catálogo do aluno: cada categoria tem um programa
        // e um edital usável ponta a ponta. Exigências opcionais → envio possível
        // sem anexos (o demo de RN12 continua sendo o Edital B). Os editais A–D
        // e os usuários acima ficam intactos (contrato público das Issues 2–6).
        ProgramaBolsa monitoria = persistirProgramaModalidade(
                "Programa de Monitoria", CategoriaPrograma.MONITORIA,
                "Monitoria de disciplinas para alunos com bom desempenho academico (dados de demonstracao).",
                new BigDecimal("700.00"), (short) 20);
        ProgramaBolsa extensao = persistirProgramaModalidade(
                "Programa de Extensao Universitaria", CategoriaPrograma.EXTENSAO,
                "Bolsa de extensao para projetos de acao comunitaria, cultura e esporte (dados de demonstracao).",
                new BigDecimal("500.00"), (short) 15);
        ProgramaBolsa auxilio = persistirProgramaModalidade(
                "Programa de Auxilio Permanencia", CategoriaPrograma.AUXILIO,
                "Auxilio financeiro de permanencia para alunos em vulnerabilidade socioeconomica (dados de demonstracao).",
                new BigDecimal("400.00"), (short) 10);
        ProgramaBolsa apoioPesquisa = persistirProgramaModalidade(
                "Programa de Apoio a Pesquisa", CategoriaPrograma.APOIO_PESQUISA,
                "Apoio a projetos de pesquisa junior e iniciacao cientifica voluntaria (dados de demonstracao).",
                new BigDecimal("800.00"), (short) 8);

        Edital editalMonitoria = editalBase(monitoria, "11", (short) 2026,
                LocalDate.now().minusDays(3), LocalDateTime.now().minusDays(2), LocalDateTime.now().plusDays(45));
        Edital editalExtensao = editalBase(extensao, "12", (short) 2026,
                LocalDate.now().minusDays(3), LocalDateTime.now().minusDays(2), LocalDateTime.now().plusDays(45));
        Edital editalAuxilio = editalBase(auxilio, "13", (short) 2026,
                LocalDate.now().minusDays(3), LocalDateTime.now().minusDays(2), LocalDateTime.now().plusDays(45));
        Edital editalApoio = editalBase(apoioPesquisa, "14", (short) 2026,
                LocalDate.now().minusDays(3), LocalDateTime.now().minusDays(2), LocalDateTime.now().plusDays(45));

        persistirPergunta(editalMonitoria,
                "Informe a disciplina em que deseja atuar como monitor e o dominio do conteudo.", true, (short) 1);
        persistirPergunta(editalMonitoria,
                "Ja atuou como monitor desta disciplina em outro periodo?", false, (short) 2);
        persistirPergunta(editalExtensao,
                "Descreva a comunidade ou o publico beneficiado pelo seu projeto de extensao.", true, (short) 1);
        persistirPergunta(editalExtensao,
                "Possui disponibilidade para atividades em horario alternativo?", false, (short) 2);
        persistirPergunta(editalAuxilio,
                "Descreva brevemente sua situacao socioeconomica atual.", true, (short) 1);
        persistirPergunta(editalApoio,
                "Descreva o projeto de pesquisa pretendido e a linha a que ele se vincula.", true, (short) 1);
        persistirPergunta(editalApoio,
                "Participa de algum grupo de pesquisa na UPE?", false, (short) 2);

        persistirExigencia(editalMonitoria, TipoDocumento.HISTORICO_ESCOLAR, false);
        persistirExigencia(editalMonitoria, TipoDocumento.COMPROVANTE_MATRICULA, false);
        persistirExigencia(editalExtensao, TipoDocumento.CARTA_INTENCAO, false);
        persistirExigencia(editalAuxilio, TipoDocumento.COMPROVANTE_MATRICULA, false);
        persistirExigencia(editalApoio, TipoDocumento.HISTORICO_ESCOLAR, false);

        log.info("""
                [DevSeedData] Seed aplicado.
                Credenciais de demonstração:
                  ALUNO: aluno@upe.br
                  PROFESSOR: professor@upe.br
                  GERENCIADOR: gerenciador@upe.br
                  Senhas: consulte a documentação de desenvolvimento.
                Contrato público:
                  Usuarios -> aluno(id={}) | professor(id={}) | gerenciador(id={})
                  Aluno: perfil(id={}) ligado a usuario(id={})
                  Programas -> PIBIC(id={}) | Monitoria(id={}) | Extensao(id={}) | Auxilio(id={}) | ApoioPesquisa(id={})
                  Editais -> A(id={}) | B(id={}) | C(id={}) | D(id={}) | Monitoria(id={}) | Extensao(id={}) | Auxilio(id={}) | Apoio(id={})
                """,
                aluno.getId(), professor.getId(), gerenciador.getId(),
                perfilAluno.getId(), perfilAluno.getUsuario().getId(),
                programa.getId(), monitoria.getId(), extensao.getId(), auxilio.getId(), apoioPesquisa.getId(),
                editalA.getId(), editalB.getId(), editalC.getId(), editalD.getId(),
                editalMonitoria.getId(), editalExtensao.getId(), editalAuxilio.getId(), editalApoio.getId());
    }

    // ------------------------------- Helpers --------------------------------

    /** Conta quantos registros existem da entidade informada (usado para saber se o seed já foi aplicado). */
    private long count(Class<?> entity) {
        return em.createQuery(
                "SELECT COUNT(x) FROM " + entity.getSimpleName() + " x",
                Long.class
        ).getSingleResult();
    }

    /** Cria e grava um usuário de demonstração, guardando a senha já criptografada (BCrypt). */
    private Usuario persistirUsuario(
            String nome, String email, String senha, FuncaoUsuario funcao) {

        Usuario u = new Usuario();
        u.setNome(nome);
        u.setEmail(email);
        u.setSenhaHash(PASSWORD_ENCODER.encode(senha));
        u.setFuncao(funcao);
        u.setCriadoEm(LocalDateTime.now());

        em.persist(u);
        return u;
    }

    /** Cria o perfil de aluno (CPF, matrícula, curso, CRA, endereço...) ligado ao usuário aluno do seed. */
    private Aluno persistirPerfilAluno(Usuario usuario) {
        Aluno a = new Aluno();
        a.setUsuario(usuario);
        a.setCpf("00000000111");
        a.setRg("99999999-9");
        a.setDataNascimento(LocalDate.of(2003, 5, 14));
        a.setNacionalidade("Brasileira");
        a.setGenero(Genero.FEMININO);
        a.setTelefone("81990000001");
        a.setMatricula("20230001");
        a.setCurso("Sistemas de Informação");
        a.setPeriodoAtual((short) 6);
        a.setCraAtual(new BigDecimal("8.50"));
        a.setUnidadeAcademica("UPE - Campus Garanhuns");
        a.setSemestreIngresso("2023.1");
        a.setLogradouro("Rua do Estudante");
        a.setNumero("123");
        a.setBairro("Centro");
        a.setCidade("Garanhuns");
        a.setUf("PE");
        a.setCep("55290000");

        em.persist(a);
        return a;
    }

    /** Cria o programa de bolsa de demonstração (PIBIC) com janela de inscrições aberta. */
    private ProgramaBolsa persistirPrograma() {
        ProgramaBolsa p = new ProgramaBolsa();
        p.setTitulo("Programa de Iniciacao Cientifica (PIBIC)");
        p.setCategoria(CategoriaPrograma.INICIACAO_CIENTIFICA);
        p.setDescricao("Bolsa de iniciacao cientifica para alunos ativos da UPE (dados de demonstracao).");
        p.setValorMensal(new BigDecimal("900.00"));
        p.setVagas((short) 10);
        p.setPeriodoLetivo("2026.1");
        p.setDataAbertura(LocalDateTime.now().minusDays(30));
        p.setDataLimite(LocalDateTime.now().plusDays(90));
        p.setStatus(StatusPrograma.ABERTO);

        em.persist(p);
        return p;
    }

    /** Programa das demais modalidades — mesma mecânica do PIBIC, janelas dinâmicas abertas. */
    private ProgramaBolsa persistirProgramaModalidade(
            String titulo, CategoriaPrograma categoria, String descricao,
            BigDecimal valorMensal, short vagas) {
        ProgramaBolsa p = new ProgramaBolsa();
        p.setTitulo(titulo);
        p.setCategoria(categoria);
        p.setDescricao(descricao);
        p.setValorMensal(valorMensal);
        p.setVagas(vagas);
        p.setPeriodoLetivo("2026.1");
        p.setDataAbertura(LocalDateTime.now().minusDays(30));
        p.setDataLimite(LocalDateTime.now().plusDays(90));
        p.setStatus(StatusPrograma.ABERTO);

        em.persist(p);
        return p;
    }

    /** Cria e grava uma pergunta do formulário de um edital. */
    private void persistirPergunta(Edital edital, String enunciado, boolean obrigatoria, short ordemExibicao) {
        PerguntaEdital p = new PerguntaEdital();
        p.setEdital(edital);
        p.setEnunciado(enunciado);
        p.setObrigatoria(obrigatoria);
        p.setOrdemExibicao(ordemExibicao);
        em.persist(p);
    }

    /** Cria e grava uma exigência de documento de um edital. */
    private void persistirExigencia(Edital edital, TipoDocumento tipoDocumento, boolean obrigatoria) {
        ExigenciaEdital e = new ExigenciaEdital();
        e.setEdital(edital);
        e.setTipoDocumento(tipoDocumento);
        e.setObrigatorio(obrigatoria);
        em.persist(e);
    }

    /** Monta e grava um edital com os dados comuns (número, ano, datas), reaproveitado pelos editais A, B, C e D. */
    private Edital editalBase(
            ProgramaBolsa programa,
            String numero,
            short ano,
            LocalDate publicacao,
            LocalDateTime inicio,
            LocalDateTime fim) {

        Edital e = new Edital();
        e.setPrograma(programa);
        e.setNumeroEdital(numero);
        e.setAno(ano);
        e.setDataPublicacao(publicacao);
        e.setDataInicioSubmissoes(inicio);
        e.setDataFimSubmissoes(fim);
        e.setCaminhoArquivoPdf(null);

        em.persist(e);
        return e;
    }

    /** Edital A (08/2026): janela de inscrições aberta. */
    private Edital persistirEditalA(ProgramaBolsa programa) {
        return editalBase(
                programa,
                "08",
                (short) 2026,
                LocalDate.now().minusDays(25),
                LocalDateTime.now().minusDays(20),
                LocalDateTime.now().plusDays(60)
        );
    }

    /** Edital B (09/2026): janela de inscrições aberta. */
    private Edital persistirEditalB(ProgramaBolsa programa) {
        return editalBase(
                programa,
                "09",
                (short) 2026,
                LocalDate.now().minusDays(25),
                LocalDateTime.now().minusDays(20),
                LocalDateTime.now().plusDays(60)
        );
    }

    /** Edital C (07/2025): janela já encerrada, usado para demonstrar FORA_DO_PRAZO (RN05). */
    private Edital persistirEditalC(ProgramaBolsa programa) {
        return editalBase(
                programa,
                "07",
                (short) 2025,
                LocalDate.of(2025, 8, 1),
                LocalDateTime.of(2025, 8, 10, 0, 0),
                LocalDateTime.of(2025, 9, 30, 23, 59, 59)
        );
    }

    /** Edital D (10/2026): janela de inscrições aberta. */
    private Edital persistirEditalD(ProgramaBolsa programa) {
        return editalBase(
                programa,
                "10",
                (short) 2026,
                LocalDate.now().minusDays(10),
                LocalDateTime.now().minusDays(5),
                LocalDateTime.now().plusDays(75)
        );
    }

    /** Cria as perguntas de formulário dos editais A e B. */
    private void persistirPerguntas(Edital editalA, Edital editalB) {
        PerguntaEdital a1 = new PerguntaEdital();
        a1.setEdital(editalA);
        a1.setEnunciado("Descreva sua experiencia anterior com pesquisa.");
        a1.setObrigatoria(true);
        a1.setOrdemExibicao((short) 1);
        em.persist(a1);

        PerguntaEdital a2 = new PerguntaEdital();
        a2.setEdital(editalA);
        a2.setEnunciado("Possui computador dedicado ao projeto?");
        a2.setObrigatoria(false);
        a2.setOrdemExibicao((short) 2);
        em.persist(a2);

        PerguntaEdital b1 = new PerguntaEdital();
        b1.setEdital(editalB);
        b1.setEnunciado("Detalhe o plano de trabalho pretendido.");
        b1.setObrigatoria(true);
        b1.setOrdemExibicao((short) 1);
        em.persist(b1);
    }

    /** Cria as exigências de documentos dos editais A e B. */
    private void persistirExigencias(Edital editalA, Edital editalB) {
        ExigenciaEdital a1 = new ExigenciaEdital();
        a1.setEdital(editalA);
        a1.setTipoDocumento(TipoDocumento.HISTORICO_ESCOLAR);
        a1.setObrigatorio(false);
        em.persist(a1);

        ExigenciaEdital a2 = new ExigenciaEdital();
        a2.setEdital(editalA);
        a2.setTipoDocumento(TipoDocumento.COMPROVANTE_MATRICULA);
        a2.setObrigatorio(false);
        em.persist(a2);

        ExigenciaEdital b1 = new ExigenciaEdital();
        b1.setEdital(editalB);
        b1.setTipoDocumento(TipoDocumento.HISTORICO_ESCOLAR);
        b1.setObrigatorio(true);
        em.persist(b1);

        ExigenciaEdital b2 = new ExigenciaEdital();
        b2.setEdital(editalB);
        b2.setTipoDocumento(TipoDocumento.COMPROVANTE_MATRICULA);
        b2.setObrigatorio(true);
        em.persist(b2);
    }
}
