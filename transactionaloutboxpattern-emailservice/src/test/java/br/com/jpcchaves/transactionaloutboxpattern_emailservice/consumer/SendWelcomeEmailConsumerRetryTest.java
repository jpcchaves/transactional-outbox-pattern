package br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.config.MailtrapTemplatesConfigProperties;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.IEmailService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Exercises the real retry-topic chain (main -> retry-0 -> retry-1 -> dlq) against an embedded broker.
 * Backoff is shrunk to milliseconds via properties so the test runs fast.
 */
@SpringBootTest(
        classes = SendWelcomeEmailConsumerRetryTest.TestConfig.class,
        properties = {
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                "spring.kafka.consumer.auto-offset-reset=earliest",
                "kafka.consumer.retry.attempts=3",
                "kafka.consumer.retry.initial-delay-ms=100",
                "kafka.consumer.retry.multiplier=2.0",
                "kafka.consumer.retry.max-delay-ms=200"
        }
)
@EmbeddedKafka(partitions = 1, topics = {
        "send-welcome-email-topic",
        "send-welcome-email-topic-retry-0",
        "send-welcome-email-topic-retry-1",
        "send-welcome-email-topic-dlq"
})
class SendWelcomeEmailConsumerRetryTest {

    private static final String TOPIC = "send-welcome-email-topic";
    private static final String DLQ_TOPIC = "send-welcome-email-topic-dlq";

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private EmbeddedKafkaBroker broker;

    @MockitoBean
    private IEmailService emailService;

    @Test
    void invalidPayloadIsNotRetriedAndGoesStraightToDlq() {
        String eventId = UUID.randomUUID().toString();
        String poisonMessage = "not-a-json-" + eventId;

        kafkaTemplate.send(TOPIC, poisonMessage);

        assertThat(awaitDlqMessages(poisonMessage, 1, 20)).hasSize(1);
        verifyNoInteractions(emailService);
    }

    @Test
    void persistentFailureIsRetriedWithBackoffThenLandsInDlq() throws Exception {
        String eventId = UUID.randomUUID().toString();
        String message = validMessage(eventId);
        doThrow(new RuntimeException("mailtrap unavailable")).when(emailService).sendEmail(anyString(), any());

        kafkaTemplate.send(TOPIC, message);

        assertThat(awaitDlqMessages(eventId, 1, 40)).hasSize(1);
        // main attempt + 2 retries (retry-0, retry-1)
        verify(emailService, times(3)).sendEmail(anyString(), any());
    }

    @Test
    void transientFailureIsRecoveredOnRetryWithoutDlq() {
        String eventId = UUID.randomUUID().toString();
        String message = validMessage(eventId);
        doThrow(new RuntimeException("timeout")).doNothing().when(emailService).sendEmail(anyString(), any());

        kafkaTemplate.send(TOPIC, message);

        assertThat(awaitDlqMessages(eventId, 1, 6)).isEmpty();
        verify(emailService, times(2)).sendEmail(anyString(), any());
    }

    private List<String> awaitDlqMessages(String needle, int expected, int maxPolls) {
        var props = KafkaTestUtils.consumerProps(broker, "dlq-test-" + UUID.randomUUID(), false);
        props.put("auto.offset.reset", "earliest");
        List<String> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(DLQ_TOPIC));
            for (int i = 0; i < maxPolls && found.size() < expected; i++) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (record.value().contains(needle)) {
                        found.add(record.value());
                    }
                }
            }
        }
        return found;
    }

    private static String validMessage(String eventId) {
        return """
                {"id":"%s","payload":"{\\"cpf\\":\\"000\\",\\"email\\":\\"a@b.c\\",\\"firstName\\":\\"Ada\\",\\"lastName\\":\\"Lovelace\\"}","status":"CREATED","user_id":1}
                """.formatted(eventId).strip();
    }

    @Configuration
    @Import({KafkaAutoConfiguration.class, SendWelcomeEmailConsumer.class})
    @EnableConfigurationProperties(MailtrapTemplatesConfigProperties.class)
    static class TestConfig {

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }
}
