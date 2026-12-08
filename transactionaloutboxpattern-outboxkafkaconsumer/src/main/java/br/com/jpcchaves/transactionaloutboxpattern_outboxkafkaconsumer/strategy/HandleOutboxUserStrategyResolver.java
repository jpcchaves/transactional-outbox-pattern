package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class HandleOutboxUserStrategyResolver {

    private final Map<String, IHandleOutboxUserEventStrategy> strategyMap;

    public HandleOutboxUserStrategyResolver(List<IHandleOutboxUserEventStrategy> strategyList) {
        strategyMap = new HashMap<>();

        strategyList.stream()
                .map(strategy -> Map.entry(strategy.getType(), strategy))
                .forEach(entry -> strategyMap.put(entry.getKey().getOperation(), entry.getValue()));
    }

    public IHandleOutboxUserEventStrategy getStrategy(String type) {
        return strategyMap.getOrDefault(type, null);
    }
}
