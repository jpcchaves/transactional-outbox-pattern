package br.com.jpcchaves.transactionaloutboxpattern_emailservice.repository;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.WelcomeEmailOutboxModel;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.enums.WelcomeEmailOutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WelcomeEmailOutboxRepository extends JpaRepository<WelcomeEmailOutboxModel, Long> {

    Optional<WelcomeEmailOutboxModel> findByEventIdAndStatus(String eventId, WelcomeEmailOutboxStatus status);

    Optional<WelcomeEmailOutboxModel> findByEventId(String eventId);
}
