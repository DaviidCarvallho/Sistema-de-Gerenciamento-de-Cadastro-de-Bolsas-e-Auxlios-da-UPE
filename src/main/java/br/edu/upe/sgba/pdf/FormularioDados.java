package br.edu.upe.sgba.pdf;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import br.edu.upe.sgba.entity.Aluno;
import br.edu.upe.sgba.entity.RespostaSubmissao;
import br.edu.upe.sgba.entity.Submissao;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;

/**
 * Dados consolidados do formulário de inscrição (Issue #19 — RF10), já
 * resolvidos das entidades: nada de proxy LAZY chega ao {@link FormularioPdfRenderer}.
 *
 * <p>RN09: os campos acadêmicos impressos são <b>exclusivamente</b> o snapshot
 * congelado no envio ({@code cursoMomento}, {@code periodoMomento},
 * {@code craMomento}, {@code unidadeMomento}) — nunca o perfil atual do aluno.</p>
 */
public record FormularioDados(
        String protocolo,
        LocalDateTime dataEnvio,
        StatusSubmissao status,
        String tituloProjeto,
        String projetoResumo,
        String planoTrabalho,
        String alunoNome,
        String alunoEmail,
        String alunoMatricula,
        String cursoMomento,
        Short periodoMomento,
        BigDecimal craMomento,
        String unidadeMomento,
        String editalNumero,
        Short editalAno,
        String programaTitulo,
        String orientadorNome,
        List<RespostaLinha> respostas) {

    /** Enunciado + resposta do formulário do edital, na ordem de exibição. */
    public record RespostaLinha(String enunciado, String respostaTexto) {
    }

    /**
     * Monta os dados a partir da submissão, do perfil do aluno (para a matrícula)
     * e das respostas — ordenadas por {@code pergunta.ordemExibicao}.
     */
    public static FormularioDados de(Submissao s, Aluno perfil, List<RespostaSubmissao> respostas) {
        List<RespostaLinha> linhas = respostas.stream()
                .sorted(Comparator.comparing(r -> r.getPergunta().getOrdemExibicao()))
                .map(r -> new RespostaLinha(r.getPergunta().getEnunciado(), r.getRespostaTexto()))
                .toList();
        return new FormularioDados(
                s.getProtocolo(),
                s.getDataEnvio(),
                s.getStatus(),
                s.getTituloProjeto(),
                s.getProjetoResumo(),
                s.getPlanoTrabalho(),
                s.getAluno().getNome(),
                s.getAluno().getEmail(),
                perfil == null ? null : perfil.getMatricula(),
                s.getCursoMomento(),
                s.getPeriodoMomento(),
                s.getCraMomento(),
                s.getUnidadeMomento(),
                s.getEdital().getNumeroEdital(),
                s.getEdital().getAno(),
                s.getEdital().getPrograma() == null ? null : s.getEdital().getPrograma().getTitulo(),
                s.getOrientador() == null ? null : s.getOrientador().getNome(),
                linhas);
    }
}
