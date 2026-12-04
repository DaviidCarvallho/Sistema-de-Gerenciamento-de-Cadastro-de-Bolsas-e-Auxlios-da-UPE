package br.edu.upe.sgba.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.HistoricoStatus;

public interface HistoricoStatusRepository extends JpaRepository<HistoricoStatus, Long> {

    /** Lista o histórico de mudanças de status da submissão, do mais recente para o mais antigo (linha do tempo). */
    List<HistoricoStatus> findBySubmissaoIdOrderByDataHoraDesc(Long submissaoId);
}
