package br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.config.MailtrapTemplatesConfigProperties;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer.dto.OutboxUsersData;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer.dto.OutboxUsersDataPayload;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.exception.NonRetryableEventException;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.IEmailService;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto.EmailSentDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SendWelcomeEmailConsumer {

    private final IEmailService emailService;

    private final ObjectMapper objectMapper;
    private final MailtrapTemplatesConfigProperties configProperties;

    /**
     * Non-blocking retries with progressive backoff, then DLQ.
     * With attempts=3: main topic -> send-welcome-email-topic-retry-0 (after ~1min)
     * -> send-welcome-email-topic-retry-1 (after ~3min) -> send-welcome-email-topic-dlq.
     */
    @RetryableTopic(
            attempts = "${kafka.consumer.retry.attempts:3}",
            backOff = @BackOff(
                    delayString = "${kafka.consumer.retry.initial-delay-ms:60000}",
                    multiplierString = "${kafka.consumer.retry.multiplier:3.0}",
                    maxDelayString = "${kafka.consumer.retry.max-delay-ms:180000}"
            ),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            retryTopicSuffix = "-retry",
            dltTopicSuffix = "-dlq",
            exclude = NonRetryableEventException.class
    )
    @KafkaListener(topics = "${kafka.consumer.topics.send-welcome-email-topic}", groupId = "emailservice-group")
    public void consumeSendWelcomeEmailTopic(String message) {
        log.info("[{}] Consuming message from send-welcome-email-topic: {}", this.getClass().getName(), message);

        OutboxUsersData outboxUsersData;
        OutboxUsersDataPayload payload;
        try {
            outboxUsersData = objectMapper.readValue(message, OutboxUsersData.class);
            payload = objectMapper.readValue(outboxUsersData.getPayload(), OutboxUsersDataPayload.class);
        } catch (Exception e) {
            throw new NonRetryableEventException("Invalid send-welcome-email message: " + e.getMessage(), e);
        }

        EmailSentDTO emailPayload = EmailSentDTO.builder()
                .recipientEmail("jpcchaves@outlook.com")
                .recipientName(payload.getFullName())
                .senderEmail(configProperties.getSenderEmail())
                .senderNamer("TransactionOutboxPattern")
                .templateUuid(configProperties.getWelcomeEmailTemplateUuid())
                .templateVariables(Map.of("companyName", "Transactional Outbox - Email Service", "name", payload.getFullName()))
                .build();

        // Any other exception is retried through the retry topics.
        emailService.sendEmail(outboxUsersData.getId(), emailPayload);
    }

    @DltHandler
    public void handleSendWelcomeEmailDlq(
            String message,
            @Header(name = KafkaHeaders.ORIGINAL_TOPIC, required = false) String originalTopic,
            @Header(name = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String exceptionMessage
    ) {
        log.error("[{}] Message exhausted retries and was sent to DLQ | originalTopic={} | error={} | message={}",
                this.getClass().getName(), originalTopic, exceptionMessage, message);
    }
}
