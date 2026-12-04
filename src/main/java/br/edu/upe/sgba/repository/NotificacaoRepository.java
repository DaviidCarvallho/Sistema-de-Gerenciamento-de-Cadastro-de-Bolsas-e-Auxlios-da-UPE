package br.edu.upe.sgba.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.upe.sgba.entity.Notificacao;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    /** Lista as notificações do destinatário, da mais recente para a mais antiga. */
    List<Notificacao> findByDestinatarioIdOrderByCriadoEmDesc(Long destinatarioId);

    /** Busca a notificação garantindo que pertence ao destinatário (a de outro usuário resulta em 404). */
    Optional<Notificacao> findByIdAndDestinatarioId(Long id, Long destinatarioId);

    /** Conta as notificações ainda não lidas do destinatário. */
    int countByDestinatarioIdAndLidaEmIsNull(Long destinatarioId);
}
