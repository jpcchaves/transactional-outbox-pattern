package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.handler.OutboxUserTopicHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class UsersOutboxConsumer {

    private final ObjectMapper mapper = new ObjectMapper();
    private final OutboxUserTopicHandler handler;

    @KafkaListener(topics = "${kafka.consumer.topics.users-outbox-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeUsersOutboxTopic(String message) {
        log.info("[{}] Consumed message in tb_users_outbox topic: rawMessage={}", this.getClass().getName(), message);
        OutboxUsersTopicMessage response = mapper.readValue(message, OutboxUsersTopicMessage.class);
        log.info("[{}]  Consumed message in tb_users_outbox topic: mappedMessage={}", this.getClass().getName(), response);
        handler.handleUserOutboxTopicEvent(response);
    }
}
