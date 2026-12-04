package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.ExigenciaEdital;
import br.edu.upe.sgba.entity.enums.TipoDocumento;

public interface ExigenciaEditalRepository extends JpaRepository<ExigenciaEdital, Long> {
    /** Lista as exigências de documentos do edital, em ordem de cadastro. */
    List<ExigenciaEdital> findByEditalIdOrderByIdAsc(Long editalId);
    /** Busca a exigência garantindo que ela pertence ao edital informado. */
    Optional<ExigenciaEdital> findByIdAndEditalId(Long id, Long editalId);
    /** Verifica se o edital já exige este tipo de documento. */
    boolean existsByEditalIdAndTipoDocumento(Long editalId, TipoDocumento tipoDocumento);
    /** Verifica se outra exigência do edital já usa este tipo de documento — usado na atualização. */
    boolean existsByEditalIdAndTipoDocumentoAndIdNot(Long editalId, TipoDocumento tipoDocumento, Long id);
}