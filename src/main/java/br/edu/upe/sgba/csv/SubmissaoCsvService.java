package br.edu.upe.sgba.csv;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.upe.sgba.entity.Aluno;
import br.edu.upe.sgba.entity.Edital;
import br.edu.upe.sgba.entity.Submissao;
import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;
import br.edu.upe.sgba.repository.SubmissaoRepository;
import lombok.RequiredArgsConstructor;

/**
 * Exportação CSV das submissões filtradas (Issue #20 — RF18), diferencial do
 * DRS. Montagem manual (StringBuilder + escape) — decisão do time: para 11
 * colunas fixas, nenhuma dependência nova.
 *
 * <p>Reaproveita a MESMA query de filtro do painel do gerenciador (RF14/D4 —
 * {@link SubmissaoRepository#filtrar}) com {@link Pageable#unpaged()} para
 * exportar tudo que casa, sem paginação — as linhas do CSV nunca divergem do
 * painel. Os campos acadêmicos impressos são o snapshot congelado no envio
 * (RN09 — campos {@code *_Momento}), não o perfil atual do aluno.</p>
 */
@Service
@RequiredArgsConstructor
public class SubmissaoCsvService {

    /** Cabeçalho fixo do RF18 (11 colunas — edital como "numero/ano", uma coluna). */
    static final String CABECALHO =
            "protocolo;nome;matricula;curso_momento;cra_momento;periodo_momento;programa;edital;orientador;status;data_envio";

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String CRLF = "\r\n";
    private static final byte[] BOM_UTF8 = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private final SubmissaoRepository submissoes;

    /**
     * CSV completo (BOM UTF-8 + cabeçalho + linhas) das submissões que casam com
     * os filtros do painel. Sem filtro → exporta todas (inclui rascunhos: células
     * sem snapshot saem vazias — é relatório de dados, não texto de exibição).
     *
     * <p>{@code q} (busca por nome do aluno ou protocolo, insensível a maiúsculas)
     * é refinado <b>em memória sobre a mesma query</b> {@code filtrar} — sem
     * segunda query SQL e sem tocar no repositório (mandato da Issue #20).</p>
     */
    @Transactional(readOnly = true)
    public byte[] exportar(StatusSubmissao status, Long editalId, Long programaId, String q) {
        List<Submissao> achados = submissoes
                .filtrar(status, editalId, programaId, Pageable.unpaged())
                .getContent();
        if (q != null && !q.isBlank()) {
            String alvo = q.trim().toLowerCase();
            achados = achados.stream().filter(s -> casa(s, alvo)).toList();
        }
        return comBom(montarCsv(achados).getBytes(StandardCharsets.UTF_8));
    }

    /** Busca por nome/protocolo (RF18): contém, insensível a maiúsculas. */
    private static boolean casa(Submissao s, String alvo) {
        Usuario aluno = s.getAluno();
        if (aluno != null && aluno.getNome() != null
                && aluno.getNome().toLowerCase().contains(alvo)) {
            return true;
        }
        return s.getProtocolo() != null && s.getProtocolo().toLowerCase().contains(alvo);
    }

    /** Cabeçalho + uma linha CRLF por submissão. */
    static String montarCsv(List<Submissao> submissoes) {
        StringBuilder csv = new StringBuilder(CABECALHO).append(CRLF);
        for (Submissao s : submissoes) {
            csv.append(linhaDe(s)).append(CRLF);
        }
        return csv.toString();
    }

    /**
     * Escape CSV padrão: valor com ';', '"', '\n' ou '\r' vai entre aspas com '"'
     * dobrado; valor que começa com '=', '+', '-', '@', TAB, CR ou LF recebe
     * prefixo "'" (OWASP — impede a planilha de interpretar o valor como fórmula).
     */
    static String escapar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        String v = valor;
        char primeiro = v.charAt(0);
        if (primeiro == '=' || primeiro == '+' || primeiro == '-' || primeiro == '@'
                || primeiro == '\t' || primeiro == '\r' || primeiro == '\n') {
            v = "'" + v;
        }
        boolean precisaAspas = v.indexOf(';') >= 0 || v.indexOf('"') >= 0
                || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0;
        return precisaAspas ? '"' + v.replace("\"", "\"\"") + '"' : v;
    }

    /**
     * Monta uma linha do CSV com os dados da submissão (protocolo, aluno, edital, orientador, status etc.).
     */
    private static String linhaDe(Submissao s) {
        Usuario aluno = s.getAluno();
        Aluno perfil = aluno == null ? null : aluno.getAluno();
        Edital edital = s.getEdital();
        Usuario orientador = s.getOrientador();
        return Stream.of(
                        s.getProtocolo(),
                        aluno == null ? null : aluno.getNome(),
                        perfil == null ? null : perfil.getMatricula(),
                        s.getCursoMomento(),
                        s.getCraMomento() == null ? null : s.getCraMomento().toPlainString().replace('.', ','),
                        s.getPeriodoMomento() == null ? null : s.getPeriodoMomento().toString(),
                        edital == null || edital.getPrograma() == null ? null : edital.getPrograma().getTitulo(),
                        edital == null ? null : edital.getNumeroEdital() + "/" + edital.getAno(),
                        orientador == null ? null : orientador.getNome(),
                        s.getStatus() == null ? null : s.getStatus().name(),
                        s.getDataEnvio() == null ? null : FORMATO_DATA.format(s.getDataEnvio()))
                .map(SubmissaoCsvService::escapar)
                .collect(Collectors.joining(";"));
    }

    /** Coloca o BOM UTF-8 no início do arquivo para o Excel abrir os acentos corretamente. */
    private static byte[] comBom(byte[] corpo) {
        byte[] saida = new byte[BOM_UTF8.length + corpo.length];
        System.arraycopy(BOM_UTF8, 0, saida, 0, BOM_UTF8.length);
        System.arraycopy(corpo, 0, saida, BOM_UTF8.length, corpo.length);
        return saida;
    }
}
