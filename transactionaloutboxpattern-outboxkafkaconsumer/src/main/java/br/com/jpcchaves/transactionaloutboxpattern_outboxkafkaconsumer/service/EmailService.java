package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.service;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersPayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {

    public void sendWelcomeEmail(OutboxUsersPayload message) {
        log.info("[{}] Sending welcome email to user: {}", this.getClass().getName(), message.getUserData().getId());
    }
}
