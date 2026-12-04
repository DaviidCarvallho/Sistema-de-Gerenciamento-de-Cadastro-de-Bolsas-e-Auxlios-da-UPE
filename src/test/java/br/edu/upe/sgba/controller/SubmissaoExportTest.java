package br.edu.upe.sgba.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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

import br.edu.upe.sgba.entity.Edital;
import br.edu.upe.sgba.entity.PerguntaEdital;
import br.edu.upe.sgba.entity.ProgramaBolsa;
import br.edu.upe.sgba.entity.enums.CategoriaPrograma;
import br.edu.upe.sgba.entity.enums.FuncaoUsuario;
import br.edu.upe.sgba.entity.enums.StatusPrograma;
import br.edu.upe.sgba.support.AuthTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Issue #20 — GET /api/gerenciador/submissoes/exportar-csv (RF18): CSV com 11
 * colunas, mesmos filtros do painel (mesma query — sem divergência), snapshot
 * RN09 congelado, BOM UTF-8, escape CSV e acesso apenas de GERENCIADOR
 * (401 sem sessão, 403 com sessão de aluno, 400 com filtro inválido).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SubmissaoExportTest {

    private static final String CABECALHO_ESPERADO =
            "protocolo;nome;matricula;curso_momento;cra_momento;periodo_momento;programa;edital;orientador;status;data_envio";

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

    /** Guarda o id e a matrícula do aluno criado pelo teste. */
    private record AlunoCriado(Long id, String matricula) {
    }

    /** Cria um aluno de apoio via API e devolve o id e a matrícula. */
    private AlunoCriado criarAluno(String nome, String cra) {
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
    private Long criarProfessor(String nome) {
        String corpo = rest.post().uri("/api/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"nome\":\"" + nome + "\",\"email\":\"pf." + sufixoUnico()
                        + "@upe.br\",\"senha\":\"x\",\"funcao\":\"PROFESSOR\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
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
                .body("{\"programaId\":" + programaId + ",\"numeroEdital\":\"CSV" + sufixoUnico()
                        + "\",\"ano\":2026,\"dataInicioSubmissoes\":\"" + LocalDateTime.now().minusDays(1)
                        + "\",\"dataFimSubmissoes\":\"" + LocalDateTime.now().plusDays(30) + "\"}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** Cria um rascunho de submissão do aluno no edital e devolve o id. */
    private Long criarRascunho(Long alunoId, Long editalId, Long orientadorId) {
        String corpo = clienteComo(alunoId).post().uri("/api/submissoes")
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"editalId\":" + editalId + ",\"tituloProjeto\":\"Projeto CSV " + sufixoUnico()
                        + "\",\"orientadorId\":" + orientadorId + "}")
                .exchange()
                .expectStatus().isEqualTo(201)
                .returnResult(String.class).getResponseBody();
        return extrairId(corpo);
    }

    /** Responde a pergunta na submissão (PUT com a resposta), esperando 200. */
    private void responder(Long submissaoId, Long alunoId, Long perguntaId, String texto) {
        clienteComo(alunoId).put().uri("/api/submissoes/" + submissaoId)
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"respostas\":[{\"perguntaId\":" + perguntaId + ",\"respostaTexto\":\"" + texto + "\"}]}")
                .exchange()
                .expectStatus().isEqualTo(200);
    }

    /** Marca o termo de aceite da submissão. */
    private void aceitarTermo(Long submissaoId, Long alunoId) {
        clienteComo(alunoId).put().uri("/api/submissoes/" + submissaoId)
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"termoAceite\":true}")
                .exchange()
                .expectStatus().isEqualTo(200);
    }

    /** Envia a submissão (POST /enviar), esperando 200. */
    private void enviar(Long submissaoId, Long alunoId) {
        clienteComo(alunoId).post().uri("/api/submissoes/" + submissaoId + "/enviar")
                                .exchange()
                .expectStatus().isEqualTo(200);
    }

    /** Fluxo RN12 completo: pergunta (cria OU reutiliza a do edital) respondida + termo + envio. */
    private void submissaoEnviada(Long alunoId, Long editalId, Long orientadorId) {
        Long submissaoId = criarRascunho(alunoId, editalId, orientadorId);
        Long perguntaId = new TransactionTemplate(tm).execute(status -> {
            PerguntaEdital existente = em
                    .createQuery("select p from PerguntaEdital p where p.edital.id = :editalId"
                            + " order by p.ordemExibicao", PerguntaEdital.class)
                    .setParameter("editalId", editalId)
                    .getResultStream().findFirst().orElse(null);
            if (existente != null) {
                return existente.getId();
            }
            PerguntaEdital p = new PerguntaEdital();
            p.setEdital(em.find(Edital.class, editalId));
            p.setEnunciado("Por que escolheu o tema " + sufixoUnico() + "?");
            p.setObrigatoria(true);
            p.setOrdemExibicao((short) 1);
            em.persist(p);
            return p.getId();
        });
        responder(submissaoId, alunoId, perguntaId, "Por causa do tema.");
        aceitarTermo(submissaoId, alunoId);
        enviar(submissaoId, alunoId);
    }

    /** Baixa o CSV de exportação (com o filtro informado) e devolve os bytes. */
    private byte[] baixarCsv(String filtro) {
        return rest.get().uri("/api/gerenciador/submissoes/exportar-csv" + (filtro == null ? "" : filtro))
                .exchange()
                .expectStatus().isOk()
                .expectBody(byte[].class)
                .returnResult()
                .getResponseBody();
    }

    /** Converte os bytes do CSV em texto, removendo o BOM do início. */
    private static String textoSemBom(byte[] csv) {
        assertTrue(csv.length > 3 && (csv[0] & 0xFF) == 0xEF && (csv[1] & 0xFF) == 0xBB && (csv[2] & 0xFF) == 0xBF,
                "CSV deve começar com o BOM UTF-8 (EF BB BF)");
        return new String(csv, 3, csv.length - 3, StandardCharsets.UTF_8);
    }

    /** Parser mínimo de CSV com aspas (células de uma linha sem \n embutido). */
    private static List<String> celulasDaLinha(String linha) {
        List<String> celulas = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean emAspas = false;
        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (emAspas) {
                if (c == '"') {
                    if (i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                        atual.append('"');
                        i++;
                    } else {
                        emAspas = false;
                    }
                } else {
                    atual.append(c);
                }
            } else if (c == '"') {
                emAspas = true;
            } else if (c == ';') {
                celulas.add(atual.toString());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        celulas.add(atual.toString());
        return celulas;
    }

    // ------------------------------ testes ------------------------------

    /** O gerenciador exporta o CSV: status 200, tipo text/csv e cabeçalho esperado. */
    @Test
    void gerenciadorExportaCsv() {
        AlunoCriado aluno = criarAluno("Maria da Conceição", "8.50");
        Long orientadorId = criarProfessor("Dr. Pedro Oliveira");
        Long editalId = criarEditalAberto(criarPrograma());
        submissaoEnviada(aluno.id(), editalId, orientadorId);

        var resultado = rest.get().uri("/api/gerenciador/submissoes/exportar-csv")
                .exchange()
                .expectStatus().isOk()
                .expectBody(byte[].class)
                .returnResult();

        String contentType = resultado.getResponseHeaders().getFirst("Content-Type");
        assertTrue(contentType.startsWith("text/csv"), "Content-Type: " + contentType);
        assertTrue(contentType.toLowerCase().contains("utf-8"), "charset UTF-8: " + contentType);
        String disposition = resultado.getResponseHeaders().getFirst("Content-Disposition");
        assertTrue(disposition.contains("attachment"), "Content-Disposition: " + disposition);
        assertTrue(disposition.contains("submissoes-" + LocalDate.now() + ".csv"),
                "filename com data: " + disposition);

        String texto = textoSemBom(resultado.getResponseBody());
        String[] linhas = texto.split("\r\n");
        assertEquals(CABECALHO_ESPERADO, linhas[0], "cabeçalho fixo de 11 colunas");

        // a DB é compartilhada entre testes: a linha deste teste é a que tem a matrícula única
        String linhaAlvo = null;
        for (String linha : linhas) {
            if (linha.contains(aluno.matricula())) {
                linhaAlvo = linha;
                break;
            }
        }
        assertTrue(linhaAlvo != null, "linha da submissão deste teste deve estar no CSV");

        List<String> celulas = celulasDaLinha(linhaAlvo);
        assertEquals(11, celulas.size());
        assertTrue(celulas.get(0).matches("#\\d{4}-\\d{4}"), "protocolo: " + celulas.get(0));
        assertEquals("Maria da Conceição", celulas.get(1));
        assertEquals(aluno.matricula(), celulas.get(2));
        assertEquals("Sistemas de Informação", celulas.get(3), "curso do snapshot");
        assertEquals("8,50", celulas.get(4), "CRA do snapshot (vírgula pt-BR)");
        assertEquals("6", celulas.get(5), "período do snapshot");
        assertEquals("Programa de Teste", celulas.get(6));
        assertTrue(celulas.get(7).matches("CSV\\w+/2026"), "edital numero/ano: " + celulas.get(7));
        assertEquals("Dr. Pedro Oliveira", celulas.get(8));
        assertEquals("RECEBIDA", celulas.get(9));
        assertTrue(celulas.get(10).matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}"),
                "data de envio: " + celulas.get(10));
    }

    /** O CSV tem as mesmas submissões que o painel para o mesmo filtro. */
    @Test
    void linhasBatemComOPainelMesmoFiltro() {
        Long programaId = criarPrograma();
        Long editalA = criarEditalAberto(programaId);
        Long editalB = criarEditalAberto(programaId);
        AlunoCriado alunoA = criarAluno("Aluno do Edital A", "7.00");
        AlunoCriado alunoB = criarAluno("Aluno do Edital B", "7.10");
        submissaoEnviada(alunoA.id(), editalA, null);
        submissaoEnviada(alunoB.id(), editalB, null);

        // filtro por edital: export == painel
        String csvA = textoSemBom(baixarCsv("?editalId=" + editalA));
        String corpoPainelA = rest.get().uri("/api/gerenciador/submissoes?editalId=" + editalA
                        + "&page=0&size=50")
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class).getResponseBody();
        Matcher totalPainel = Pattern.compile("\"totalElements\":(\\d+)").matcher(corpoPainelA);
        assertTrue(totalPainel.find(), "painel sem totalElements: " + corpoPainelA);
        int linhasDeDadosA = Integer.parseInt(totalPainel.group(1));
        String[] linhasA = csvA.split("\r\n");
        assertEquals(1 + linhasDeDadosA, linhasA.length, "1 linha por submissão do painel (edital A)");
        assertTrue(csvA.contains("Aluno do Edital A"));
        assertFalse(csvA.contains("Aluno do Edital B"), "filtro por edital A não traz o B");

        // filtro combinado status+edital
        String csvCombinado = textoSemBom(baixarCsv("?status=RECEBIDA&editalId=" + editalB));
        String[] linhasB = csvCombinado.split("\r\n");
        assertEquals(2, linhasB.length, "1 cabeçalho + 1 linha do edital B");
        assertTrue(csvCombinado.contains("Aluno do Edital B"));

        // ?q= sem correspondência → só o cabeçalho (busca em memória ativa; ver teste qFiltraPorNomeOuProtocolo)
        String csvQSemMatch = textoSemBom(baixarCsv("?editalId=" + editalA + "&q=inexistente-qualquer"));
        assertEquals(CABECALHO_ESPERADO + "\r\n", csvQSemMatch, "q sem match → só cabeçalho");
    }

    /** RN09: o CSV mostra o CRA do momento do envio, não o atual do aluno. */
    @Test
    void provaRN09CraCongelado() {
        AlunoCriado aluno = criarAluno("Aluno CRA Congelado CSV", "8.50");
        Long editalId = criarEditalAberto(criarPrograma());
        submissaoEnviada(aluno.id(), editalId, null);

        clienteComo(aluno.id()).put().uri("/api/alunos/" + aluno.id())              // RN09 — CRA muda DEPOIS do envio
                                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"craAtual\":9.90}")
                .exchange()
                .expectStatus().isEqualTo(200);

        String texto = textoSemBom(baixarCsv("?status=RECEBIDA"));
        assertTrue(texto.contains("8,50"), "CRA do snapshot deve permanecer 8,50");
        assertFalse(texto.contains("9,90"), "CRA atualizado não pode aparecer");
        assertFalse(texto.contains("9.90"), "CRA atualizado não pode aparecer");
    }

    /** Filtro de status inválido responde 400. */
    @Test
    void statusInvalidoRecebe400() {
        String corpo = rest.get().uri("/api/gerenciador/submissoes/exportar-csv?status=LIXO")
                .exchange()
                .expectStatus().isBadRequest()
                .returnResult(String.class).getResponseBody();
        assertTrue(corpo.contains("ARGUMENTO_INVALIDO"), "corpo D2: " + corpo);
    }

    /** Exportar sem sessão responde 401. */
    @Test
    void semSessaoRecebe401() {
        RestTestClient anonimo = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + porta)
                .build();
        anonimo.get().uri("/api/gerenciador/submissoes/exportar-csv")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    /** Aluno tentando exportar recebe 403. */
    @Test
    void sessaoAlunoRecebe403() {
        RestTestClient aluno = AuthTestSupport.clienteAutenticado(porta, ctx, FuncaoUsuario.ALUNO);
        String corpo = aluno.get().uri("/api/gerenciador/submissoes/exportar-csv")
                .exchange()
                .expectStatus().isForbidden()
                .returnResult(String.class).getResponseBody();
        assertTrue(corpo.contains("PERMISSAO_INSUFICIENTE"), "corpo D2: " + corpo);
    }

    /** Valores com separador, aspas ou quebra de linha saem escapados no CSV. */
    @Test
    void escapaValoresEspeciais() {
        // \\n no Java vira escape JSON; o nome real do usuário contém uma quebra de linha
        AlunoCriado aluno = criarAluno("Aluno\\nQuebrado", "6.50");
        // aspas escapadas no JSON; o nome real do orientador contém " e ;
        Long orientadorId = criarProfessor("Gerente \\\"X\\\"; Jr.");
        Long editalId = criarEditalAberto(criarPrograma());
        submissaoEnviada(aluno.id(), editalId, orientadorId);

        String texto = textoSemBom(baixarCsv(null));
        assertTrue(texto.contains("\"Gerente \"\"X\"\"; Jr.\""),
                "orientador com ; e \" em aspas com \" dobrado");
        assertTrue(texto.contains("\"Aluno\nQuebrado\""),
                "nome com \\n entre aspas (quebra fica dentro da célula)");
    }

    /** O parâmetro q filtra por nome do aluno ou por protocolo. */
    @Test
    void qFiltraPorNomeOuProtocolo() {
        Long programaId = criarPrograma();
        Long editalId = criarEditalAberto(programaId);
        AlunoCriado alunoA = criarAluno("Beatriz Seara Unica", "7.00");
        AlunoCriado alunoB = criarAluno("Carlos Ferrari Unico", "7.10");
        submissaoEnviada(alunoA.id(), editalId, null);
        submissaoEnviada(alunoB.id(), editalId, null);

        // busca por nome (fragmento único do nome de A)
        String csvPorNome = textoSemBom(baixarCsv("?q=Seara"));
        assertTrue(csvPorNome.contains("Beatriz Seara Unica"), "nome bate → linha presente");
        assertFalse(csvPorNome.contains("Carlos Ferrari Unico"), "outros alunos ficam fora");

        // busca por protocolo (protocolo real de A, obtido do painel)
        String corpoPainel = rest.get().uri("/api/gerenciador/submissoes?editalId=" + editalId
                        + "&page=0&size=50")
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class).getResponseBody();
        Matcher protocolos = Pattern.compile("(#\\d{4}-\\d{4})").matcher(corpoPainel);
        assertTrue(protocolos.find(), "painel sem protocolo: " + corpoPainel);
        String protocoloAlvo = protocolos.group(1);

        String csvPorProtocolo = textoSemBom(baixarCsv("?q=" + protocoloAlvo.substring(1)));
        assertTrue(csvPorProtocolo.contains(protocoloAlvo), "protocolo bate → linha presente");
        List<String> linhasDados = new ArrayList<>();
        for (String linha : csvPorProtocolo.split("\r\n")) {
            linhasDados.add(linha);
        }
        assertEquals(2, linhasDados.size(), "cabeçalho + 1 linha (protocolo único)");
    }

    /** Rascunho (sem protocolo/envio) aparece no CSV sem causar NullPointerException. */
    @Test
    void rascunhoApareceSemFiltroSemNpe() {
        AlunoCriado aluno = criarAluno("Aluno Rascunho CSV", "6.00");
        criarRascunho(aluno.id(), criarEditalAberto(criarPrograma()), null);   // sem envio

        String texto = textoSemBom(baixarCsv(null));
        String linhaRascunho = null;
        for (String linha : texto.split("\r\n")) {
            if (linha.contains("Aluno Rascunho CSV")) {
                linhaRascunho = linha;
            }
        }
        assertTrue(linhaRascunho != null, "rascunho deve aparecer no export sem filtro");
        List<String> celulas = celulasDaLinha(linhaRascunho);
        assertEquals("", celulas.get(0), "protocolo vazio");
        assertEquals(aluno.matricula(), celulas.get(2), "matrícula vem do perfil atual (não é snapshot)");
        assertEquals("", celulas.get(3), "curso_momento vazio");
        assertEquals("", celulas.get(4), "cra do snapshot vazio");
        assertEquals("", celulas.get(5), "período do snapshot vazio");
        assertEquals("", celulas.get(10), "data de envio vazia");
        assertEquals("RASCUNHO", celulas.get(9));
    }
}
