package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.DocumentoAnexo;
import br.edu.upe.sgba.entity.enums.TipoDocumento;

public interface DocumentoAnexoRepository extends JpaRepository<DocumentoAnexo, Long> {

    /** Lista os documentos anexados à submissão. */
    List<DocumentoAnexo> findBySubmissaoId(Long submissaoId);

    /** Busca o documento garantindo que pertence à submissão informada. */
    Optional<DocumentoAnexo> findByIdAndSubmissaoId(Long id, Long submissaoId);

    /**
     * Verifica se a submissão já tem documento do tipo informado (usado para checar as exigências obrigatórias no envio — RN12).
     */
    boolean existsBySubmissaoIdAndTipoDocumento(Long submissaoId, TipoDocumento tipoDocumento);

    /** Conta os documentos anexados à submissão (exibido no painel). */
    int countBySubmissaoId(Long submissaoId);
}
