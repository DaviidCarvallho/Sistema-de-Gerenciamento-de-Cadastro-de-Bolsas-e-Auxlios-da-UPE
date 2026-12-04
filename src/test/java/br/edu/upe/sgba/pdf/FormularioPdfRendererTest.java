package br.edu.upe.sgba.pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.edu.upe.sgba.entity.enums.StatusSubmissao;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

/**
 * Issue #19 (RF10/RNF05) — template do formulário: blocos do cabeçalho ao
 * rodapé, snapshot RN09, ordem de ordemExibicao, campos ausentes ("—") e
 * texto com quebra de linha. Extração de texto com o próprio OpenPDF.
 */
class FormularioPdfRendererTest {

    private final FormularioPdfRenderer renderer = new FormularioPdfRenderer();

    /** Extrai o texto de um PDF para os testes conferirem o conteúdo. */
    private static String textoDoPdf(byte[] pdf) throws Exception {
        try (PdfReader reader = new PdfReader(pdf)) {
            PdfTextExtractor extrator = new PdfTextExtractor(reader);
            StringBuilder texto = new StringBuilder();
            for (int pagina = 1; pagina <= reader.getNumberOfPages(); pagina++) {
                texto.append(extrator.getTextFromPage(pagina)).append('\n');
            }
            return texto.toString();
        }
    }

    /** Cria uma linha de resposta (enunciado, ordem e texto) para os dados do formulário. */
    private static FormularioDados.RespostaLinha linha(String enunciado, String ordem, String texto) {
        return new FormularioDados.RespostaLinha(enunciado + ordem, texto);
    }

    /** Monta dados de formulário completos para o teste do renderizador. */
    private static FormularioDados dadosCompletos() {
        return new FormularioDados(
                "#2026-0001",
                LocalDateTime.of(2026, 3, 10, 14, 30),
                StatusSubmissao.RECEBIDA,
                "Jardins verticais e microclima",
                "Estudo do microclima urbano.",
                "Revisão, medições e artigo.",
                "Maria da Conceição Silva",
                "maria.conceicao@upe.br",
                "21260000AA",
                "Sistemas de Informação",
                (short) 6,
                new BigDecimal("8.50"),
                "UPE Campus Garanhuns",
                "T2026-01",
                (short) 2026,
                "Bolsa de Iniciação Científica",
                "Dr. Pedro Oliveira",
                List.of(
                        linha("Por que escolheu o tema? (ordem ", "1)", "Por causa do microclima."),
                        linha("Como medirá os resultados? (ordem ", "2)", "Com sensores e log de dados."),
                        linha("Que materiais usará? (ordem ", "3)", "Plântulas e substrato.")));
    }

    /** Gera um PDF válido com todos os blocos (cabeçalho, aluno, projeto, respostas e rodapé). */
    @Test
    void geraPdfValidoComTodosOsBlocos() throws Exception {
        byte[] pdf = renderer.render(dadosCompletos());

        assertTrue(pdf.length > 5 && pdf[0] == '%' && pdf[1] == 'P' && pdf[2] == 'D' && pdf[3] == 'F',
                "deve começar com %PDF-");

        String texto = textoDoPdf(pdf);
        assertTrue(texto.contains("Universidade de Pernambuco (UPE)"));
        assertTrue(texto.contains("SGBA"));
        assertTrue(texto.contains("Formulário de Inscrição"));
        assertTrue(texto.contains("Edital nº T2026-01/2026"));
        assertTrue(texto.contains("Bolsa de Iniciação Científica"));

        assertTrue(texto.contains("Maria da Conceição Silva"), "nome com acento");
        assertTrue(texto.contains("maria.conceicao@upe.br"));
        assertTrue(texto.contains("21260000AA"), "matrícula");
        assertTrue(texto.contains("Sistemas de Informação"), "snapshot: curso");
        assertTrue(texto.contains("UPE Campus Garanhuns"), "snapshot: unidade");
        assertTrue(texto.contains("8.50"), "snapshot: CRA");

        assertTrue(texto.contains("Jardins verticais e microclima"));
        assertTrue(texto.contains("Estudo do microclima urbano."));
        assertTrue(texto.contains("Revisão, medições e artigo."));
        assertTrue(texto.contains("Dr. Pedro Oliveira"), "orientador");

        assertTrue(texto.contains("#2026-0001"), "protocolo");
        assertTrue(texto.contains("10/03/2026 14:30"), "data de envio dd/MM/yyyy HH:mm");
        assertTrue(texto.contains("RECEBIDA"), "status");
    }

    /** As respostas aparecem no PDF na ordem em que foram informadas. */
    @Test
    void respostasNaOrdemInformada() throws Exception {
        String texto = textoDoPdf(renderer.render(dadosCompletos()));

        int ordem1 = texto.indexOf("(ordem 1)");
        int ordem2 = texto.indexOf("(ordem 2)");
        int ordem3 = texto.indexOf("(ordem 3)");
        assertTrue(ordem1 >= 0 && ordem2 >= 0 && ordem3 >= 0);
        assertTrue(ordem1 < ordem2 && ordem2 < ordem3, "ordemExibicao vence a ordem da lista");
    }

    /** Campos ausentes aparecem como traço, sem NullPointerException. */
    @Test
    void camposAusentesViramTracoSemNpe() throws Exception {
        FormularioDados dados = new FormularioDados(
                null, null, null, "Título", null, null,
                "Aluno Sem Perfil", "aluno@upe.br", null,
                null, null, null, null,
                "T2026-01", (short) 2026, null,
                null, List.of());

        byte[] pdf = renderer.render(dados);
        assertTrue(pdf[0] == '%' && pdf[1] == 'P' && pdf[2] == 'D' && pdf[3] == 'F');

        String texto = textoDoPdf(pdf);
        assertTrue(texto.contains("—"), "valores ausentes viram —");
        assertFalse(texto.contains("Respostas ao formulário"), "sem respostas → sem bloco de respostas");
        assertFalse(texto.contains("ORIENTADOR"), "não deve estourar com orientador nulo");
    }

    /** Resposta com quebra de linha é renderizada corretamente. */
    @Test
    void respostaComQuebraDeLinha() throws Exception {
        FormularioDados dados = new FormularioDados(
                null, null, null, "Título", null, null,
                "Aluno", "a@b.br", null, null, null, null, null,
                "E1", (short) 2026, null, null,
                List.of(new FormularioDados.RespostaLinha(
                        "Descreva sua rotina?", "primeira linha\nsegunda linha")));

        String texto = textoDoPdf(renderer.render(dados));
        assertTrue(texto.contains("primeira linha"));
        assertTrue(texto.contains("segunda linha"));
    }
}
