package br.edu.upe.sgba.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.Edital;

public interface EditalRepository extends JpaRepository<Edital, Long> {
    /** Lista, com paginação, os editais de um programa. */
    Page<Edital> findByProgramaId(Long programaId, Pageable pageable);
    /** Busca o edital pelo número e ano. */
    Optional<Edital> findByNumeroEditalAndAno(String numeroEdital, Short ano);
    /** Verifica se já existe edital com este número e ano. */
    boolean existsByNumeroEditalAndAno(String numeroEdital, Short ano);
    /** Verifica se outro edital já usa este número e ano — usado na atualização. */
    boolean existsByNumeroEditalAndAnoAndIdNot(String numeroEdital, Short ano, Long id);
}