package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.RespostaSubmissao;

public interface RespostaSubmissaoRepository extends JpaRepository<RespostaSubmissao, Long> {

    /** Lista as respostas do formulário já salvas na submissão. */
    List<RespostaSubmissao> findBySubmissaoId(Long submissaoId);

    /** Busca a resposta de uma pergunta na submissão (usada para atualizar a resposta em vez de duplicar). */
    Optional<RespostaSubmissao> findBySubmissaoIdAndPerguntaId(Long submissaoId, Long perguntaId);
}
