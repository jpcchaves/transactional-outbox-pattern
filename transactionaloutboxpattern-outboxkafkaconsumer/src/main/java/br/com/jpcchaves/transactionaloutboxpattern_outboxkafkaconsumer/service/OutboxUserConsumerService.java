package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.service;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.model.UsersOutboxModel;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.producer.WelcomeEmailProducer;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.repository.UserOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.model.enums.UsersOutboxStatus.PROCESSED;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxUserConsumerService {

    private final UserOutboxRepository outboxRepository;
    private final WelcomeEmailProducer welcomeEmailProducer;

    @Transactional
    public void sendWelcomeEmail(OutboxUsersTopicMessage message) {
        log.info("[{}] Sending welcome email to user with the given id={}", this.getClass().getName(), message.getPayload().getUserData().getId());
        UsersOutboxModel outboxUser = outboxRepository.findById(UUID.fromString(message.getPayload().getUserData().getId()))
                .orElseThrow(() -> {
                    log.error("[{}] OutboxUserId not found with the given id={}", this.getClass().getName(), message.getPayload().getUserData().getId());
                    return new RuntimeException("OutboxUserId not found with the given id: " + message.getPayload().getUserData().getId());
                });

        if (outboxUser.getStatus().equals(PROCESSED)) {
            log.info("[{}] OutboxUserId already processed with the given id={}", this.getClass().getName(), message.getPayload().getUserData().getId());
            return;
        }

        welcomeEmailProducer.setSendWelcomeEmailTopic(message.getPayload().getUserData());

        updateOutboxUserStatus(outboxUser);
    }

    private void updateOutboxUserStatus(UsersOutboxModel outboxUser) {
        log.info("[{}] Updating OutboxUserId with the given id={}", this.getClass().getName(), outboxUser.getUser().getId());

        outboxUser.setStatus(PROCESSED);

        outboxRepository.save(outboxUser);

        log.info("[{}] OutboxUserId updated successfully with the given id={}", this.getClass().getName(), outboxUser.getUser().getId());
    }
}
