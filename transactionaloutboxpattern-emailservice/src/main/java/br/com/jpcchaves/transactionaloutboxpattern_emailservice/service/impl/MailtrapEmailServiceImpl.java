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

        var welcomeEmailOutboxModel = welcomeEmailOutboxRepository.findByEventIdAndStatus(eventId, SENT_SUCCESSFULLY);

        welcomeEmailOutboxModel.ifPresentOrElse(_ ->
                        log.info("[{}] Email already sent successfully for eventId={}. Skipping sending email.", this.getClass().getSimpleName(), eventId),
                () -> {
                    WelcomeEmailOutboxModel newWelcomeEmailOutboxModel = new WelcomeEmailOutboxModel();

                    newWelcomeEmailOutboxModel.setEventId(eventId);
                    newWelcomeEmailOutboxModel.setStatus(PENDING_TO_SEND);

                    newWelcomeEmailOutboxModel = welcomeEmailOutboxRepository.save(newWelcomeEmailOutboxModel);

                    try {
                        MailtrapMail mailtrapMail = MailtrapMail.builder()
                                .from(new Address(emailSentDTO.getSenderEmail(), emailSentDTO.getSenderNamer()))
                                .to(List.of(new Address(emailSentDTO.getRecipientEmail(), emailSentDTO.getRecipientName())))
                                .subject(emailSentDTO.getSubject())
                                .templateUuid(emailSentDTO.getTemplateUuid())
                                .templateVariables(emailSentDTO.getTemplateVariables())
                                .build();

                        mailtrapClient.send(mailtrapMail);

                        newWelcomeEmailOutboxModel.setStatus(SENT_SUCCESSFULLY);
                    } catch (Exception e) {
                        newWelcomeEmailOutboxModel.setStatus(FAILED_TO_SEND);
                        log.error("[{}] Error sending email to {}: {} | request={}", this.getClass().getSimpleName(), emailSentDTO.getRecipientEmail(), e.getMessage(), emailSentDTO);
                        throw new RuntimeException("Error sending email to " + emailSentDTO.getRecipientEmail(), e);
                    } finally {
                        welcomeEmailOutboxRepository.save(newWelcomeEmailOutboxModel);
                    }
                });
    }
}
