package br.edu.upe.sgba.pdf;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.upe.sgba.entity.Aluno;
import br.edu.upe.sgba.entity.Submissao;
import br.edu.upe.sgba.exception.RecursoNaoEncontradoException;
import br.edu.upe.sgba.repository.AlunoRepository;
import br.edu.upe.sgba.repository.RespostaSubmissaoRepository;
import br.edu.upe.sgba.repository.SubmissaoRepository;
import br.edu.upe.sgba.service.SubmissaoService;
import lombok.RequiredArgsConstructor;

/**
 * Orquestra a geração do formulário de inscrição em PDF (Issue #19 — RF10/RNF05).
 *
 * <p>Isolamento RN06: a regra de visibilidade <b>não é reimplementada</b> — a
 * chamada a {@link SubmissaoService#detalhe(Long, Long)} aplica dono OU
 * GERENCIADOR (404 sem vazar existência) e o 404 de id inexistente; só então o
 * grafo da submissão é carregado para renderizar. O PDF é gerado em memória a
 * cada pedido (nada é gravado no banco ou no disco).</p>
 */
@Service
@RequiredArgsConstructor
public class FormularioPdfService {

    private final SubmissaoService submissoesServico;   // RN06 — regra única de visibilidade
    private final SubmissaoRepository submissoes;
    private final AlunoRepository alunos;
    private final RespostaSubmissaoRepository respostasRepository;
    private final FormularioPdfRenderer renderer;

    /**
     * Gera o formulário da submissão para o usuário corrente (dono OU gerenciador).
     * Rascunho sem protocolo → {@code formulario-rascunho-{id}.pdf}.
     */
    @Transactional(readOnly = true)
    public FormularioPdf gerar(Long id, Long usuarioId) {
        submissoesServico.detalhe(id, usuarioId);       // RN06: 404 inexistente / não dono-gerenciador
        Submissao s = submissoes.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.porId("Submissao", id));
        Aluno perfil = alunos.findById(s.getAluno().getId()).orElse(null);
        byte[] conteudo = renderer.render(
                FormularioDados.de(s, perfil, respostasRepository.findBySubmissaoId(id)));
        return new FormularioPdf(nomeArquivo(s), conteudo);
    }

    /**
     * Define o nome do arquivo: formulario-{protocolo}.pdf, ou formulario-rascunho-{id}.pdf se ainda não houver protocolo.
     */
    private static String nomeArquivo(Submissao s) {
        return s.getProtocolo() != null
                ? "formulario-" + s.getProtocolo() + ".pdf"
                : "formulario-rascunho-" + s.getId() + ".pdf";
    }
}
