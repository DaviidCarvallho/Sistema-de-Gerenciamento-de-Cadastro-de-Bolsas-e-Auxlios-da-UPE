package br.edu.upe.sgba.pdf;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Template do formulário de inscrição em PDF (Issue #19 — RF10/RNF05),
 * renderizado com OpenPDF sobre {@link FormularioDados} (sem entidades LAZY).
 *
 * <p>É gerado em memória ({@link ByteArrayOutputStream}) a cada pedido — nada é
 * gravado no banco ou no disco. O snapshot do mérito (RN09) aparece rotulado
 * como "no momento do envio"; valor ausente (rascunho) vira "—", nunca NPE.</p>
 */
@Component
public final class FormularioPdfRenderer {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String AUSENTE = "—";

    private final Font fonteTitulo = FontFactory.getFont(FontFactory.HELVETICA, 14, Font.BOLD);
    private final Font fonteSecao = FontFactory.getFont(FontFactory.HELVETICA, 11, Font.BOLD);
    private final Font fonteRotulo = FontFactory.getFont(FontFactory.HELVETICA, 10, Font.BOLD);
    private final Font fonteNormal = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private final Font fonteFina = FontFactory.getFont(FontFactory.HELVETICA, 9);

    /** Renderiza o formulário completo; devolve os bytes de um PDF válido (%PDF-...). */
    public byte[] render(FormularioDados d) {
        Document doc = new Document(PageSize.A4, 48, 48, 48, 56);
        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            PdfWriter.getInstance(doc, saida);
            doc.addTitle("Formulário de Inscrição — SGBA");
            doc.addAuthor("SGBA");
            doc.open();
            try {
                montarCabecalho(doc, d);
                montarAluno(doc, d);
                montarProjeto(doc, d);
                montarRespostas(doc, d);
                montarRodape(doc, d);
            } finally {
                doc.close(); // materializa o PDF mesmo que um bloco falhe depois do open
            }
            return saida.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar o formulário em PDF", e);
        }
    }

    // ------------------------------ blocos ------------------------------

    /** Escreve o cabeçalho do PDF: instituição, nome do sistema, título do formulário e edital/programa. */
    private void montarCabecalho(Document doc, FormularioDados d) throws Exception {
        Paragraph topo = new Paragraph("Universidade de Pernambuco (UPE)", fonteFina);
        doc.add(topo);

        Paragraph sgba = new Paragraph("SGBA — Sistema de Gestão de Bolsas Acadêmicas", fonteTitulo);
        sgba.setSpacingBefore(4);
        doc.add(sgba);

        Paragraph formulario = new Paragraph("Formulário de Inscrição", fonteSecao);
        formulario.setSpacingBefore(10);
        doc.add(formulario);

        String edital = "Edital nº " + d.editalNumero() + "/" + d.editalAno()
                + (d.programaTitulo() == null ? "" : " — " + d.programaTitulo());
        Paragraph linhaEdital = new Paragraph(edital, fonteNormal);
        linhaEdital.setSpacingBefore(2);
        doc.add(linhaEdital);
    }

    /** Escreve o bloco "Dados do aluno" (nome, e-mail, matrícula e snapshot de curso, período e CRA do envio). */
    private void montarAluno(Document doc, FormularioDados d) throws Exception {
        doc.add(secao("Dados do aluno"));
        doc.add(rotuloValor("Nome", d.alunoNome()));
        doc.add(rotuloValor("E-mail", d.alunoEmail()));
        doc.add(rotuloValor("Matrícula", d.alunoMatricula()));
        doc.add(rotuloValor("Curso (no momento do envio)", d.cursoMomento()));
        doc.add(rotuloValor("Período (no momento do envio)", inteiro(d.periodoMomento())));
        doc.add(rotuloValor("CRA (no momento do envio)", cra(d)));
        doc.add(rotuloValor("Unidade acadêmica (no momento do envio)", d.unidadeMomento()));
    }

    /** Escreve o bloco "Projeto": título, resumo, plano de trabalho, orientador e status. */
    private void montarProjeto(Document doc, FormularioDados d) throws Exception {
        doc.add(secao("Projeto"));
        doc.add(rotuloValor("Título", d.tituloProjeto()));
        doc.add(rotuloValor("Resumo", d.projetoResumo()));
        doc.add(rotuloValor("Plano de trabalho", d.planoTrabalho()));
        doc.add(rotuloValor("Orientador", d.orientadorNome()));
        doc.add(rotuloValor("Status", d.status() == null ? null : d.status().name()));
    }

    /** Escreve as respostas do formulário numeradas; se não houver respostas, o bloco é omitido. */
    private void montarRespostas(Document doc, FormularioDados d) throws Exception {
        if (d.respostas().isEmpty()) {
            return; // sem respostas o PDF simplesmente sai sem o bloco (não é erro)
        }
        doc.add(secao("Respostas ao formulário"));
        int numero = 1;
        for (FormularioDados.RespostaLinha linha : d.respostas()) {
            Paragraph enunciado = new Paragraph(numero + ". " + linha.enunciado(), fonteRotulo);
            enunciado.setSpacingBefore(8);
            doc.add(enunciado);
            doc.add(new Paragraph(linha.respostaTexto(), fonteNormal));
            numero++;
        }
    }

    /** Escreve o rodapé com o protocolo e a data de envio. */
    private void montarRodape(Document doc, FormularioDados d) throws Exception {
        Paragraph rodape = new Paragraph(
                "Protocolo: " + (d.protocolo() == null ? AUSENTE : d.protocolo())
                        + " — Enviado em "
                        + (d.dataEnvio() == null ? AUSENTE : FORMATO_DATA.format(d.dataEnvio())),
                fonteRotulo);
        rodape.setSpacingBefore(16);
        doc.add(rodape);
    }

    // ------------------------------ helpers ------------------------------

    /** Cria o parágrafo de título de uma seção do PDF. */
    private Paragraph secao(String texto) {
        Paragraph p = new Paragraph(texto, fonteSecao);
        p.setSpacingBefore(14);
        return p;
    }

    /** Cria uma linha "Rótulo: valor"; valor ausente aparece como o texto padrão de ausência. */
    private Paragraph rotuloValor(String rotulo, String valor) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(rotulo + ": ", fonteRotulo));
        p.add(new Chunk(valor == null ? AUSENTE : valor, fonteNormal));
        p.setSpacingBefore(2);
        return p;
    }

    /** Converte um número curto em texto, devolvendo nulo quando não há valor. */
    private String inteiro(Short valor) {
        return valor == null ? null : valor.toString();
    }

    /** Formata o CRA do momento do envio como texto, ou nulo quando não há valor. */
    private String cra(FormularioDados d) {
        return d.craMomento() == null ? null : d.craMomento().toPlainString();
    }
}
