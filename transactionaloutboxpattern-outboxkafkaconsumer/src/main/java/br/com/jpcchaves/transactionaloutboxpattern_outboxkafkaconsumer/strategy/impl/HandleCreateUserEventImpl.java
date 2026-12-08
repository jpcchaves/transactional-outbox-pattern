package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.strategy.impl;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.enums.DebeziumOperationType;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.service.OutboxUserConsumerService;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.strategy.IHandleOutboxUserEventStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HandleCreateUserEventImpl implements IHandleOutboxUserEventStrategy {

    private final OutboxUserConsumerService outboxUserConsumerService;

    @Override
    public DebeziumOperationType getType() {
        return DebeziumOperationType.CREATE;
    }

    @Override
    public void handleEvent(OutboxUsersTopicMessage message) {
        outboxUserConsumerService.sendWelcomeEmail(message);
    }
}
