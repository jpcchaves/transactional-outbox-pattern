package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.producer;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersPayload;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.service.KafkaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WelcomeEmailProducer {

    private final KafkaService kafkaService;

    @Value("${kafka.producer.topics.send-welcome-email-topic}")
    private String sendWelcomeEmailTopic;

    public void setSendWelcomeEmailTopic(OutboxUsersPayload message) {
        log.info("[{}] Sending welcome email to user: {}", this.getClass().getName(), message.getUserData().getId());
        kafkaService.sendMessageSync(sendWelcomeEmailTopic, message);
    }
}
