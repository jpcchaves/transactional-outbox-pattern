package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.repository;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.model.UsersOutboxModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserOutboxRepository extends JpaRepository<UsersOutboxModel, UUID> {
}
