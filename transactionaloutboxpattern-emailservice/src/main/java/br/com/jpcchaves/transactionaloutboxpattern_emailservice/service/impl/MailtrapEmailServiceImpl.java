package br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.impl;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.WelcomeEmailOutboxModel;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.repository.WelcomeEmailOutboxRepository;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.IEmailService;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto.EmailSentDTO;
import io.mailtrap.client.MailtrapClient;
import io.mailtrap.model.request.emails.Address;
import io.mailtrap.model.request.emails.MailtrapMail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

import static br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.enums.WelcomeEmailOutboxStatus.FAILED_TO_SEND;
import static br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.enums.WelcomeEmailOutboxStatus.PENDING_TO_SEND;
import static br.com.jpcchaves.transactionaloutboxpattern_emailservice.model.enums.WelcomeEmailOutboxStatus.SENT_SUCCESSFULLY;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailtrapEmailServiceImpl implements IEmailService {

    private final MailtrapClient mailtrapClient;
    private final WelcomeEmailOutboxRepository welcomeEmailOutboxRepository;

    @Override
    public void sendEmail(String eventId, EmailSentDTO emailSentDTO) {
        log.info("[{}] Sending email to {} | request={}", this.getClass().getSimpleName(), emailSentDTO.getRecipientEmail(), emailSentDTO);

        var outbox = welcomeEmailOutboxRepository.findByEventId(eventId)
                .orElseGet(() -> welcomeEmailOutboxRepository.save(new WelcomeEmailOutboxModel(eventId, PENDING_TO_SEND)));

        if (outbox.getStatus() == SENT_SUCCESSFULLY) {
            log.info("[{}] Email already sent successfully for eventId={}. Skipping sending email.", this.getClass().getSimpleName(), eventId);
            return;
        }

        try {
            MailtrapMail mailtrapMail = MailtrapMail.builder()
                    .from(new Address(emailSentDTO.getSenderEmail(), emailSentDTO.getSenderNamer()))
                    .to(List.of(new Address(emailSentDTO.getRecipientEmail(), emailSentDTO.getRecipientName())))
                    .subject(emailSentDTO.getSubject())
                    .templateUuid(emailSentDTO.getTemplateUuid())
                    .templateVariables(emailSentDTO.getTemplateVariables())
                    .build();

            mailtrapClient.send(mailtrapMail);

            outbox.setStatus(SENT_SUCCESSFULLY);
            welcomeEmailOutboxRepository.save(outbox);
        } catch (Exception e) {
            outbox.setStatus(FAILED_TO_SEND);
            welcomeEmailOutboxRepository.save(outbox);
            log.error("[{}] Error sending email to {}: {} | request={}", this.getClass().getSimpleName(), emailSentDTO.getRecipientEmail(), e.getMessage(), emailSentDTO);
            throw new RuntimeException("Error sending email to " + emailSentDTO.getRecipientEmail(), e);
        }
    }
}
