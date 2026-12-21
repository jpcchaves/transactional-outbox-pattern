package br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.config.MailtrapTemplatesConfigProperties;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer.dto.OutboxUsersData;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer.dto.OutboxUsersDataPayload;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.IEmailService;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto.EmailSentDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.annotation.KafkaListener;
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

    @KafkaListener(topics = "${kafka.consumer.topics.send-welcome-email-topic}", groupId = "emailservice-group")
    public void consumeSendWelcomeEmailTopic(String message) {
        log.info("[{}] Consuming message from send-welcome-email-topic: {}", this.getClass().getName(), message);
        try {
            OutboxUsersData outboxUsersData = objectMapper.readValue(message, OutboxUsersData.class);
            OutboxUsersDataPayload payload = objectMapper.readValue(
                    outboxUsersData.getPayload(),
                    OutboxUsersDataPayload.class
            );

            EmailSentDTO emailPayload = EmailSentDTO.builder()
                    .recipientEmail("jpcchaves@outlook.com")
                    .recipientName(payload.getFirstName() + " " + payload.getLastName())
                    .senderEmail("jpcchaves@demomailtrap.co")
                    .senderNamer("TransactionOutboxPattern")
                    .templateUuid(configProperties.getWelcomeEmailTemplateUuid())
                    .templateVariables(Map.of("companyName", "TransactionalOutboxPatttern", "name", payload.getFirstName() + " " + payload.getLastName()))
                    .build();

            emailService.sendEmail(outboxUsersData.getId(), emailPayload);
        } catch (Exception e) {
            log.error("[{}] Error consuming message from send-welcome-email-topic: {} | message={}", this.getClass().getName(), e.getMessage(), message);
            throw new RuntimeException("Error consuming message from send-welcome-email-topic: " + e.getMessage(), e);
        }
    }
}
