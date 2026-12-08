package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.handler;

import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.consumer.dto.OutboxUsersTopicMessage;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.strategy.HandleOutboxUserStrategyResolver;
import br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.strategy.IHandleOutboxUserEventStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxUserTopicHandler {

    private final HandleOutboxUserStrategyResolver strategyResolver;

    public void handleUserOutboxTopicEvent(OutboxUsersTopicMessage message) {
        log.info("[{}] Handling create user event: {}", this.getClass().getName(), message);
        IHandleOutboxUserEventStrategy strategy = strategyResolver.getStrategy(message.getPayload().getOperation());

        if (strategy == null) {
            log.info("[{}] No strategy found for operation: {}", this.getClass().getName(), message.getPayload().getOperation());
            return;
        }

        log.info("[{}] Strategy found for operation: {}", this.getClass().getName(), message.getPayload().getOperation());
        strategy.handleEvent(message);
    }
}
