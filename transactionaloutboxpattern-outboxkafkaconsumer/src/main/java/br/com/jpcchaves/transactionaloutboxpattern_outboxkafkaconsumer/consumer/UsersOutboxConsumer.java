package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class UsersOutboxConsumer {

    private final ObjectMapper mapper = new ObjectMapper();

    @KafkaListener(topics = "outbox.public.tb_users_outbox", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeUsersOutboxTopic(String message) {

        var response = mapper.readValue(message, OutboxUsersTopicMessage.class);

        log.info("[{}] Consumed message: {}", this.getClass().getName(), response);
    }
}
