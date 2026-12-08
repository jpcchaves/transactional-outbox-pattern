package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.service;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.model.UsersOutboxModel;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.model.enums.UsersOutboxStatus;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.repository.UserOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxUserConsumerService {

    private final UserOutboxRepository outboxRepository;
    private final EmailService emailService;

    @Transactional
    public void sendWelcomeEmail(OutboxUsersTopicMessage message) {
        log.info("[{}] Sending welcome email to user with the given id={}", this.getClass().getName(), message.getPayload().getUserData().getId());
        emailService.sendWelcomeEmail(message.getPayload());

        updateOutboxUserStatus(message.getPayload().getUserData().getId());
    }

    private void updateOutboxUserStatus(String outboxUserId) {
        log.info("[{}] Updating OutboxUserId with the given id={}", this.getClass().getName(), outboxUserId);

        UsersOutboxModel outboxUser = outboxRepository.findById(UUID.fromString(outboxUserId))
                .orElseThrow(() -> {
                    log.error("[{}] OutboxUserId not found with the given id={}", this.getClass().getName(), outboxUserId);
                    return new RuntimeException("OutboxUserId not found with the given id: " + outboxUserId);
                });

        outboxUser.setStatus(UsersOutboxStatus.PROCESSED);

        outboxRepository.save(outboxUser);

        log.info("[{}] OutboxUserId updated successfully with the given id={}", this.getClass().getName(), outboxUserId);
    }
}
