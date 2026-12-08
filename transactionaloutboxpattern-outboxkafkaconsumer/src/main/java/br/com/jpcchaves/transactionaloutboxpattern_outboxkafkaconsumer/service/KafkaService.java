package br.com.jpcchaves.transactionaloutboxpattern_outboxkafkaconsumer.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.ExecutionException;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaService {

    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendMessageSync(String topic, Object message) {
        try {
            kafkaTemplate.send(topic, objectMapper.writeValueAsString((message))).get();
        } catch (InterruptedException | ExecutionException e) {
            log.error("[{}] Error sending evento to kafka toopic={} message={}", this.getClass().getName(), topic, message, e);
            throw new RuntimeException("Error sending event to kafka topic: " + topic + "with message: " + message, e);
        } catch (JacksonException e) {
            log.error("[{}] Error serializing message to JSON for kafka topic={} message={}", this.getClass().getName(), topic, message, e);
            throw new RuntimeException("Error serializing message to JSON for kafka topic: " + topic + "with message: " + message, e);
        }
    }
}
