package br.edu.upe.sgba.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.edu.upe.sgba.entity.Aluno;
import br.edu.upe.sgba.entity.Edital;
import br.edu.upe.sgba.entity.ProgramaBolsa;
import br.edu.upe.sgba.entity.Submissao;
import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;

/**
 * Issue #20 — montagem do CSV do RF18: 11 colunas fixas (decisão registrada no
 * plano), separador ';', escape de ';'/aspas/quebra de linha, defesa de injeção
 * de fórmula e snapshot RN09 (campos *_Momento). Sem Spring — entidades são POJOs.
 */
class SubmissaoCsvServiceTest {

    private static final String CABECALHO_ESPERADO =
            "protocolo;nome;matricula;curso_momento;cra_momento;periodo_momento;programa;edital;orientador;status;data_envio";

    /** Monta em memória uma submissão completa (aluno, edital, orientador, respostas) para o teste. */
    private Submissao submissaoCompleta() {
        Usuario aluno = new Usuario();
        aluno.setNome("Maria da Conceição");
        aluno.setEmail("maria@upe.br");

        Aluno perfil = new Aluno();
        perfil.setMatricula("21260000AA");
        aluno.setAluno(perfil);

        Usuario orientador = new Usuario();
        orientador.setNome("Dr. Pedro Oliveira");

        ProgramaBolsa programa = new ProgramaBolsa();
        programa.setTitulo("Bolsa de Iniciação Científica");

        Edital edital = new Edital();
        edital.setNumeroEdital("T2026-01");
        edital.setAno((short) 2026);
        edital.setPrograma(programa);

        Submissao s = new Submissao();
        s.setProtocolo("#2026-0001");
        s.setStatus(StatusSubmissao.RECEBIDA);
        s.setDataEnvio(LocalDateTime.of(2026, 3, 10, 14, 30));
        s.setAluno(aluno);
        s.setEdital(edital);
        s.setOrientador(orientador);
        s.setCursoMomento("Sistemas de Informação");
        s.setPeriodoMomento((short) 6);
        s.setCraMomento(new BigDecimal("8.50"));
        s.setUnidadeMomento("UPE Campus Garanhuns");
        return s;
    }

    // ------------------------------ escapar ------------------------------

    /** Escape do CSV: valores com ';', aspas ou quebra de linha vão entre aspas. */
    @Test
    void escapaSeparadorAspasEQuebraDeLinha() {
        assertEquals("\"a;b\"", SubmissaoCsvService.escapar("a;b"));
        assertEquals("\"di\"\"xo\"", SubmissaoCsvService.escapar("di\"xo"));
        assertEquals("\"linha1\nlinha2\"", SubmissaoCsvService.escapar("linha1\nlinha2"));
        assertEquals("simples", SubmissaoCsvService.escapar("simples"));
        assertEquals("", SubmissaoCsvService.escapar(""));
        assertEquals("", SubmissaoCsvService.escapar(null));
    }

    /** Valores que começam com =, +, - ou @ ganham prefixo para não virarem fórmula no Excel. */
    @Test
    void prefixaFormulaInjetavel() {
        assertEquals("'=SOMA(1)", SubmissaoCsvService.escapar("=SOMA(1)"));
        assertEquals("'+2", SubmissaoCsvService.escapar("+2"));
        assertEquals("'@cmd", SubmissaoCsvService.escapar("@cmd"));
        assertEquals("'-(nota)", SubmissaoCsvService.escapar("-(nota)"));
        // TAB/CR/LF iniciais também disparam fórmulas em planilhas (OWASP CSV injection)
        assertEquals("'\t=SOMA(1)", SubmissaoCsvService.escapar("\t=SOMA(1)"));
        assertEquals("\"'\r=cmd\"", SubmissaoCsvService.escapar("\r=cmd"));
        assertEquals("\"'\n=cmd\"", SubmissaoCsvService.escapar("\n=cmd"));
    }

    // ------------------------------ montarCsv ------------------------------

    /** O cabeçalho tem as 11 colunas na ordem definida no RF18. */
    @Test
    void cabecalhoCom11ColunasNaOrdemDoRf18() {
        String csv = SubmissaoCsvService.montarCsv(List.of());
        assertEquals(CABECALHO_ESPERADO + "\r\n", csv, "lista vazia → só o cabeçalho, com CRLF");
    }

    /** Cada campo da submissão cai na coluna correta. */
    @Test
    void linhaMapeiaCamposEOrdenaColunas() {
        String csv = SubmissaoCsvService.montarCsv(List.of(submissaoCompleta()));

        String[] linhas = csv.split("\r\n");
        assertEquals(2, linhas.length);
        assertEquals(CABECALHO_ESPERADO, linhas[0]);

        String[] celulas = linhas[1].split(";", -1);
        assertEquals(11, celulas.length);
        assertEquals("#2026-0001", celulas[0]);              // protocolo
        assertEquals("Maria da Conceição", celulas[1]);      // nome
        assertEquals("21260000AA", celulas[2]);              // matricula (perfil)
        assertEquals("Sistemas de Informação", celulas[3]);  // curso do SNAPSHOT (RN09)
        assertEquals("8,50", celulas[4]);                    // cra do snapshot, vírgula pt-BR
        assertEquals("6", celulas[5]);                       // periodo do snapshot
        assertEquals("Bolsa de Iniciação Científica", celulas[6]); // programa
        assertEquals("T2026-01/2026", celulas[7]);           // edital numero/ano (1 coluna)
        assertEquals("Dr. Pedro Oliveira", celulas[8]);      // orientador
        assertEquals("RECEBIDA", celulas[9]);                // status
        assertEquals("10/03/2026 14:30", celulas[10]);       // data de envio
    }

    /** Rascunho gera células vazias, sem NullPointerException. */
    @Test
    void rascunhoGeraCelulasVaziasSemNpe() {
        Usuario aluno = new Usuario();
        aluno.setNome("Aluno Rascunho");

        ProgramaBolsa programa = new ProgramaBolsa();
        programa.setTitulo("Bolsa");

        Edital edital = new Edital();
        edital.setNumeroEdital("T2026-02");
        edital.setAno((short) 2026);
        edital.setPrograma(programa);

        Submissao s = new Submissao();
        s.setStatus(StatusSubmissao.RASCUNHO);   // sem protocolo, sem envio, sem orientador,
        s.setAluno(aluno);                       // sem perfil, sem snapshot (RN09)
        s.setEdital(edital);

        String[] celulas = SubmissaoCsvService.montarCsv(List.of(s)).split("\r\n")[1].split(";", -1);
        assertEquals(11, celulas.length);
        assertEquals("", celulas[0], "protocolo");
        assertEquals("Aluno Rascunho", celulas[1], "nome");
        assertEquals("", celulas[2], "matricula");
        assertEquals("", celulas[3], "curso_momento");
        assertEquals("", celulas[4], "cra_momento");
        assertEquals("", celulas[5], "periodo_momento");
        assertEquals("Bolsa", celulas[6], "programa");
        assertEquals("T2026-02/2026", celulas[7], "edital");
        assertEquals("", celulas[8], "orientador");
        assertEquals("RASCUNHO", celulas[9], "status");
        assertEquals("", celulas[10], "data_envio");
    }

    /** Valor especial dentro de uma linha completa sai entre aspas. */
    @Test
    void valorEspecialNaLinhaVaiEntreAspas() {
        Submissao s = submissaoCompleta();
        s.getOrientador().setNome("Dr. \"X\"; Jr.");

        String linha = SubmissaoCsvService.montarCsv(List.of(s)).split("\r\n")[1];
        assertTrue(linha.contains("\"Dr. \"\"X\"\"; Jr.\""),
                "orientador com ; e \" entre aspas com \" dobrado: " + linha);
    }
}
