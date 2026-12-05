package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.repository;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<UserModel, Long> {
}
