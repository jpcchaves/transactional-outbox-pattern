package br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.impl;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.IEmailService;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto.EmailSentDTO;
import io.mailtrap.client.MailtrapClient;
import io.mailtrap.model.request.emails.Address;
import io.mailtrap.model.request.emails.MailtrapMail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailtrapEmailServiceImpl implements IEmailService {

    private final MailtrapClient mailtrapClient;

    @Override
    public void sendEmail(EmailSentDTO emailSentDTO) {
        log.info("[{}] Sending email to {} | request={}", this.getClass().getSimpleName(), emailSentDTO.getRecipientEmail(), emailSentDTO);
        try {
            MailtrapMail mailtrapMail = MailtrapMail.builder()
                    .from(new Address(emailSentDTO.getSenderEmail(), emailSentDTO.getSenderNamer()))
                    .to(List.of(new Address(emailSentDTO.getRecipientEmail(), emailSentDTO.getRecipientName())))
                    .subject(emailSentDTO.getSubject())
                    .templateUuid(emailSentDTO.getTemplateUuid())
                    .templateVariables(emailSentDTO.getTemplateVariables())
                    .build();

            mailtrapClient.send(mailtrapMail);
        } catch (Exception e) {
            log.error("[{}] Error sending email to {}: {} | request={}", this.getClass().getSimpleName(), emailSentDTO.getRecipientEmail(), e.getMessage(), emailSentDTO);
            throw new RuntimeException("Error sending email to " + emailSentDTO.getRecipientEmail(), e);
        }
    }
}
