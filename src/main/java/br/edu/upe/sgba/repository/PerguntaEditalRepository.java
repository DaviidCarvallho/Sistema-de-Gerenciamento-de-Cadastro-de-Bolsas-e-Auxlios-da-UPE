package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.PerguntaEdital;

public interface PerguntaEditalRepository extends JpaRepository<PerguntaEdital, Long> {
    /** Lista as perguntas do edital na ordem de exibição. */
    List<PerguntaEdital> findByEditalIdOrderByOrdemExibicaoAsc(Long editalId);
    /** Busca a pergunta garantindo que ela pertence ao edital informado. */
    Optional<PerguntaEdital> findByIdAndEditalId(Long id, Long editalId);
    /** Verifica se já existe pergunta do edital com esta ordem de exibição. */
    boolean existsByEditalIdAndOrdemExibicao(Long editalId, Short ordemExibicao);
    /** Verifica se outra pergunta do edital já usa esta ordem — usado na atualização. */
    boolean existsByEditalIdAndOrdemExibicaoAndIdNot(Long editalId, Short ordemExibicao, Long id);
}