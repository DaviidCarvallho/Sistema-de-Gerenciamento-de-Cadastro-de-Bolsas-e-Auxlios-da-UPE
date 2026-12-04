package br.edu.upe.sgba.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

import br.edu.upe.sgba.entity.Edital;
import br.edu.upe.sgba.entity.PerguntaEdital;
import br.edu.upe.sgba.entity.ProgramaBolsa;
import br.edu.upe.sgba.entity.enums.CategoriaPrograma;
import br.edu.upe.sgba.entity.enums.StatusPrograma;
import br.edu.upe.sgba.support.AuthTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Issue #19 — GET /api/submissoes/{id}/formulario-pdf (RF10/RNF05):
 * dono/gerenciador baixam (RN06 reutilizada), outros → 404 sem vazar
 * existência, id inexistente → 404 D2, sem sessão → 401, snapshot RN09
 * congelado e respostas na ordem de ordemExibicao.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FormularioPdfTest {

    @LocalServerPort
    private int porta;

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager tm;

    @Autowired
    private ApplicationContext ctx;

    private RestTestClient rest;

    private final java.util.Map<Long, RestTestClient> clientesPorUsuario = new java.util.HashMap<>();

    /** Sessão do usuário (as contas de teste usam a senha "x"); substitui o antigo header X-Usuario-Id. */
    private RestTestClient clienteComo(Long usuarioId) {
        return clientesPorUsuario.computeIfAbsent(usuarioId,
                id -> AuthTestSupport.clienteComo(porta, ctx, id, "x"));
    }

    /** Roda antes de cada teste: prepara o cliente HTTP (e, quando necessário, o usuário logado). */
    @BeforeEach
    void setUp() {
        clientesPorUsuario.clear();
        rest = AuthTestSupport.clienteAutenticado(porta, ctx);
    }

    // ------------------------------ helpers ------------------------------

    /** Gera um sufixo único para evitar colisão de e-mails e números entre testes. */
    private static String sufixoUnico() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    /** Extrai do JSON de resposta o id (campo "id" ou "usuarioId"). */
    private static long extrairId(String corpo) {
        Matcher m = Pattern.compile("\"(?:id|usuarioId)\":(\\d+)").matcher(corpo);
        assertTrue(m.find(), "corpo sem id: " + corpo);
        return Long.parseLong(m.group(1));
    }

    /** Extrai o texto de um PDF para os testes conferirem o conteúdo. */
    private String textoDoPdf(byte[] pdf) throws Exception {
        try (PdfReader reader = new PdfReader(pdf)) {
            PdfTextExtractor extrator = new PdfTextExtractor(reader);
            StringBuilder texto = new StringBuilder();
            for (int pagina = 1; pagina <= reader.getNumberOfPages(); pagina++) {
                texto.append(extrator.getTextFromPage(pagina)).append('\n');
            }
            return texto.toString();
        }
    }

    /** Cria um programa de bolsa de apoio ao teste e devolve o id. */
    private Long criarPrograma() {
        return new TransactionTemplate(tm).execute(status -> {
            ProgramaBolsa p = new ProgramaBolsa();
            p.setTitulo("Programa de Teste");
            p.setCategoria(CategoriaPrograma.INICIACAO_CIENTIFICA);
            p.setValorMensal(new BigDecimal("500.00"));
            p.setVagas((short) 10);
            p.setPeriodoLetivo("2026.2");
            p.setDataAbertura(LocalDateTime.now().minusDays(1));
            p.setDataLimite(LocalDateTime.now().plusDays(30));
            p.setStatus(StatusPrograma.ABERTO);
            em.persist(p);
            return p.getId();
        });
    }

    /** Cria um edital com janela de inscrições aberta e devolve o id. */
    private Long criarEditalAberto(Long programaId) {
        String corpo = rest.post().uri("/api/editais")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"programaId\":" + programaId + ",\"numeroEdital\":\"PDF" + sufixoUnico()
                        + "\",\"ano\":2026,\"dataInicioSubmissoes\":\"" + LocalDateTime.now().minusDays(1)
                        + "\",\"dataFimSubmissoes\":\"" + LocalDateTime.now().plusDays(30) + "\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** Cria uma pergunta no edital e devolve o id. */
    private Long criarPergunta(Long editalId, short ordemExibicao, String enunciado) {
        return new TransactionTemplate(tm).execute(status -> {
            PerguntaEdital p = new PerguntaEdital();
            p.setEdital(em.find(Edital.class, editalId));
            p.setEnunciado(enunciado);
            p.setObrigatoria(true);
            p.setOrdemExibicao(ordemExibicao);
            em.persist(p);
            return p.getId();
        });
    }

    /** Cria ALUNO com perfil completo; devolve o usuarioId (== id do Aluno, @MapsId). */
    private Long criarAluno(String nome, String cra) {
        String numeros = String.format("%010d",
                Math.abs(java.util.concurrent.ThreadLocalRandom.current().nextLong() % 10_000_000_000L));
        String corpo = rest.post().uri("/api/alunos")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"usuario\":{\"nome\":\"" + nome + "\",\"email\":\"al." + sufixoUnico()
                        + "@upe.br\",\"senha\":\"x\"},\"cpf\":\"1" + numeros + "\",\"matricula\":\"2" + numeros
                        + "\",\"craAtual\":" + cra + ",\"curso\":\"Sistemas de Informação\",\"periodoAtual\":6,"
                        + "\"unidadeAcademica\":\"UPE Campus Garanhuns\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** Guarda o id e a matrícula do aluno criado pelo teste. */
    private record AlunoCriado(Long id, String matricula) {
    }

    /** Cria um aluno com matrícula e CRA definidos e devolve o id e a matrícula. */
    private AlunoCriado criarAlunoComMatricula(String nome, String cra) {
        String numeros = String.format("%010d",
                Math.abs(java.util.concurrent.ThreadLocalRandom.current().nextLong() % 10_000_000_000L));
        String corpo = rest.post().uri("/api/alunos")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"usuario\":{\"nome\":\"" + nome + "\",\"email\":\"al." + sufixoUnico()
                        + "@upe.br\",\"senha\":\"x\"},\"cpf\":\"1" + numeros + "\",\"matricula\":\"2" + numeros
                        + "\",\"craAtual\":" + cra + ",\"curso\":\"Sistemas de Informação\",\"periodoAtual\":6,"
                        + "\"unidadeAcademica\":\"UPE Campus Garanhuns\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        Matcher m = Pattern.compile("\"matricula\":\"([^\"]+)\"").matcher(corpo);
        assertTrue(m.find(), "corpo sem matricula: " + corpo);
        return new AlunoCriado(extrairId(corpo), m.group(1));
    }

    /** Cria um professor de apoio (orientador) e devolve o id. */
    private Long criarProfessor() {
        String corpo = rest.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"nome\":\"Professor Teste\",\"email\":\"pf." + sufixoUnico()
                        + "@upe.br\",\"senha\":\"x\",\"funcao\":\"PROFESSOR\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** Cria um usuário gerenciador de apoio e devolve o id. */
    private Long criarGerenciador() {
        String corpo = rest.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"nome\":\"Gerente Teste\",\"email\":\"gr." + sufixoUnico()
                        + "@upe.br\",\"senha\":\"x\",\"funcao\":\"GERENCIADOR\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** Cria um rascunho de submissão do aluno no edital e devolve o id. */
    private Long criarRascunho(Long alunoId, Long editalId, Long orientadorId) {
        String corpo = clienteComo(alunoId).post().uri("/api/submissoes")
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"editalId\":" + editalId + ",\"tituloProjeto\":\"Projeto PDF " + sufixoUnico()
                        + "\",\"orientadorId\":" + orientadorId
                        + ",\"projetoResumo\":\"Resumo do projeto.\",\"planoTrabalho\":\"Plano do projeto.\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** RN12 — termoAceite true (e respostas, se houver) antes do envio. */
    private void aceitarTermo(Long submissaoId, Long alunoId) {
        clienteComo(alunoId).put().uri("/api/submissoes/" + submissaoId)
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"termoAceite\":true}")
                .exchange()
                .expectStatus().isEqualTo(200);
    }

    /** Responde a pergunta na submissão (PUT com a resposta), esperando 200. */
    private void responder(Long submissaoId, Long alunoId, Long perguntaId, String texto) {
        clienteComo(alunoId).put().uri("/api/submissoes/" + submissaoId)
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"respostas\":[{\"perguntaId\":" + perguntaId + ",\"respostaTexto\":\"" + texto + "\"}]}")
                .exchange()
                .expectStatus().isEqualTo(200);
    }

    /** Envia a submissão (POST /enviar), esperando 200. */
    private void enviar(Long submissaoId, Long alunoId) {
        clienteComo(alunoId).post().uri("/api/submissoes/" + submissaoId + "/enviar")
                                .exchange()
                .expectStatus().isEqualTo(200);
    }

    /** Baixa o formulário em PDF da submissão e devolve os bytes. */
    private byte[] baixarPdf(Long submissaoId, Long usuarioId) {
        return clienteComo(usuarioId).get().uri("/api/submissoes/" + submissaoId + "/formulario-pdf")
                                .exchange()
                .expectStatus().isOk()
                .expectBody(byte[].class)
                .returnResult()
                .getResponseBody();
    }

    /** Confere que os bytes recebidos formam um PDF (cabeçalho %PDF). */
    private static void assegurarPdf(byte[] pdf) {
        assertTrue(pdf.length > 5 && pdf[0] == '%' && pdf[1] == 'P' && pdf[2] == 'D' && pdf[3] == 'F',
                "corpo deve começar com %PDF-");
    }

    // ------------------------------ testes ------------------------------

    /** O dono da submissão consegue baixar o formulário em PDF. */
    @Test
    void donoBaixaFormulario() throws Exception {
        AlunoCriado aluno = criarAlunoComMatricula("Maria da Conceição", "8.50");
        Long professorId = criarProfessor();
        Long editalId = criarEditalAberto(criarPrograma());
        Long submissaoId = criarRascunho(aluno.id(), editalId, professorId);
        aceitarTermo(submissaoId, aluno.id());
        enviar(submissaoId, aluno.id());

        var resultado = clienteComo(aluno.id()).get().uri("/api/submissoes/" + submissaoId + "/formulario-pdf")
                                .exchange()
                .expectStatus().isOk()
                .expectBody(byte[].class)
                .returnResult();

        assertTrue(resultado.getResponseHeaders().getFirst("Content-Type").startsWith("application/pdf"),
                "Content-Type: " + resultado.getResponseHeaders().getFirst("Content-Type"));
        String disposition = resultado.getResponseHeaders().getFirst("Content-Disposition");
        assertTrue(disposition.contains("attachment"), "Content-Disposition: " + disposition);
        assertTrue(disposition.contains("formulario-#"), "filename com protocolo: " + disposition);
        assertTrue(disposition.endsWith(".pdf\""), "filename: " + disposition);

        byte[] pdf = resultado.getResponseBody();
        assegurarPdf(pdf);
        String texto = textoDoPdf(pdf);
        assertTrue(texto.contains("Maria da Conceição"), "nome do aluno");
        assertTrue(texto.contains(aluno.matricula()), "matrícula");
        Matcher protocolo = Pattern.compile("#\\d{4}-\\d{4}").matcher(texto);
        assertTrue(protocolo.find(), "protocolo no PDF");
    }

    /** O gerenciador também consegue baixar o formulário em PDF. */
    @Test
    void gerenciadorBaixaFormulario() {
        Long alunoId = criarAluno("Aluno Gerenciador", "7.00");
        Long editalId = criarEditalAberto(criarPrograma());
        Long submissaoId = criarRascunho(alunoId, editalId, null);
        aceitarTermo(submissaoId, alunoId);
        enviar(submissaoId, alunoId);

        Long gerenciadorId = criarGerenciador();
        assegurarPdf(baixarPdf(submissaoId, gerenciadorId));
    }

    /** Outro aluno recebe 404 (não vaza a existência da submissão — RN06). */
    @Test
    void outroAlunoRecebe404SemVazar() {
        Long donoId = criarAluno("Aluno Dono", "6.00");
        Long outroId = criarAluno("Aluno Intruso", "5.00");
        Long editalId = criarEditalAberto(criarPrograma());
        Long submissaoId = criarRascunho(donoId, editalId, null);

        String corpo = clienteComo(outroId).get().uri("/api/submissoes/" + submissaoId + "/formulario-pdf")
                                .exchange()
                .expectStatus().isNotFound()
                .returnResult(String.class).getResponseBody();

        assertTrue(corpo.contains("RECURSO_NAO_ENCONTRADO"), "corpo D2: " + corpo);
        assertFalse(corpo.contains("403"), "não vaza existência com 403");
    }

    /** Id de submissão inexistente responde 404 no formato padrão. */
    @Test
    void idInexistenteRecebe404D2() {
        String corpo = clienteComo(criarAluno("Aluno Qualquer", "6.00")).get().uri("/api/submissoes/999999/formulario-pdf")
                                .exchange()
                .expectStatus().isNotFound()
                .returnResult(String.class).getResponseBody();

        assertTrue(corpo.contains("\"status\":404"), "corpo D2: " + corpo);
        assertTrue(corpo.contains("RECURSO_NAO_ENCONTRADO"), "corpo D2: " + corpo);
    }

    /** Baixar o formulário sem sessão responde 401. */
    @Test
    void semSessaoRecebe401() {
        RestTestClient anonimo = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + porta)
                .build();

        anonimo.get().uri("/api/submissoes/1/formulario-pdf")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    /** RN09: o PDF mostra o CRA do momento do envio, mesmo depois de o CRA do aluno mudar. */
    @Test
    void provaRN09CraCongelado() throws Exception {
        Long alunoId = criarAluno("Aluno CRA Congelado", "8.50");
        Long editalId = criarEditalAberto(criarPrograma()); // sem perguntas → envio sem pendências
        Long submissaoId = criarRascunho(alunoId, editalId, null);
        aceitarTermo(submissaoId, alunoId);
        enviar(submissaoId, alunoId);

        clienteComo(alunoId).put().uri("/api/alunos/" + alunoId)                     // RN09 — muda o CRA DEPOIS do envio
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"craAtual\":9.90}")
                .exchange()
                .expectStatus().isEqualTo(200);

        String texto = textoDoPdf(baixarPdf(submissaoId, alunoId));
        assertTrue(texto.contains("8.50"), "CRA do snapshot deve permanecer 8.50");
        assertFalse(texto.contains("9.90"), "o CRA atualizado NÃO pode aparecer no PDF");
    }

    /** As respostas aparecem no PDF na ordem de exibição das perguntas. */
    @Test
    void respostasNaOrdemDeExibicao() throws Exception {
        Long alunoId = criarAluno("Aluno Ordinal", "7.00");
        Long editalId = criarEditalAberto(criarPrograma());

        String enunciadoB = "Por que escolheu o tema B " + sufixoUnico() + "?";
        String enunciadoA = "Por que escolheu o tema A " + sufixoUnico() + "?";
        Long perguntaB = criarPergunta(editalId, (short) 2, enunciadoB);   // criada fora de ordem
        Long perguntaA = criarPergunta(editalId, (short) 1, enunciadoA);

        Long submissaoId = criarRascunho(alunoId, editalId, null);
        responder(submissaoId, alunoId, perguntaA, "Resposta para A");
        responder(submissaoId, alunoId, perguntaB, "Resposta para B");
        aceitarTermo(submissaoId, alunoId);
        enviar(submissaoId, alunoId);

        String texto = textoDoPdf(baixarPdf(submissaoId, alunoId));
        assertTrue(texto.contains(enunciadoA) && texto.contains(enunciadoB), "enunciados no PDF");
        assertTrue(texto.indexOf(enunciadoA) < texto.indexOf(enunciadoB),
                "ordemExibicao (1 antes de 2) vence a ordem de criação");
    }

    /** Um rascunho sem respostas ainda gera um PDF válido. */
    @Test
    void rascunhoSemRespostasGeraPdf() throws Exception {
        Long alunoId = criarAluno("Aluno Rascunho", "6.00");
        Long editalId = criarEditalAberto(criarPrograma());
        Long submissaoId = criarRascunho(alunoId, editalId, null);     // sem respostas, sem envio

        var resultado = clienteComo(alunoId).get().uri("/api/submissoes/" + submissaoId + "/formulario-pdf")
                                .exchange()
                .expectStatus().isOk()
                .expectBody(byte[].class)
                .returnResult();

        String disposition = resultado.getResponseHeaders().getFirst("Content-Disposition");
        assertTrue(disposition.contains("formulario-rascunho-"), "filename de rascunho: " + disposition);

        byte[] pdf = resultado.getResponseBody();
        assegurarPdf(pdf);
        String texto = textoDoPdf(pdf);
        assertTrue(texto.contains("RASCUNHO"), "status do rascunho");
        assertTrue(texto.contains("—"), "campos ausentes (protocolo/snapshot) viram —");
        assertFalse(texto.contains("Respostas ao formulário"), "sem respostas → sem bloco");
    }
}
