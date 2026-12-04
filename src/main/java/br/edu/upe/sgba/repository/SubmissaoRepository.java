package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.upe.sgba.entity.Submissao;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;

public interface SubmissaoRepository extends JpaRepository<Submissao, Long> {

    /** Lista as submissões do aluno, da mais recente para a mais antiga. */
    List<Submissao> findByAlunoIdOrderByCriadoEmDesc(Long alunoId);

    /** Verifica se o aluno já tem submissão neste edital (RN08: uma por edital). */
    boolean existsByAlunoIdAndEditalId(Long alunoId, Long editalId);

    /** Busca a submissão pelo protocolo gerado no envio. */
    Optional<Submissao> findByProtocolo(String protocolo);

    /** Verifica se um protocolo já existe (usado ao gerar um novo protocolo único). */
    boolean existsByProtocolo(String protocolo);

    /** Conta os protocolos que começam com o prefixo ("#ano-"), base do contador anual. */
    long countByProtocoloStartingWith(String prefixo);

    /** Lista, com paginação, as submissões de um edital. */
    Page<Submissao> findByEditalId(Long editalId, Pageable pageable);

    /** RF14 — painel do gerenciador com filtros combináveis por status/edital/programa (D4). */
    @Query("""
            select s from Submissao s
            where (:status is null or s.status = :status)
              and (:editalId is null or s.edital.id = :editalId)
              and (:programaId is null or s.edital.programa.id = :programaId)
            """)
    Page<Submissao> filtrar(@Param("status") StatusSubmissao status,
                            @Param("editalId") Long editalId,
                            @Param("programaId") Long programaId,
                            Pageable pageable);
}
