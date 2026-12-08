package br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SendWelcomeEmailConsumer {

    @KafkaListener(topics = "${kafka.consumer.topics.send-welcome-email-topic}", groupId = "emailservice-group")
    public void consumeSendWelcomeEmailTopic(String message) {
        log.info("[{}] Consuming message from send-welcome-email-topic: {}", this.getClass().getName(), message);
    }
}
