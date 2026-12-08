package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.strategy;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.enums.DebeziumOperationType;

public interface IHandleOutboxUserEventStrategy {
    DebeziumOperationType getType();

    void handleEvent(OutboxUsersTopicMessage message);
}
