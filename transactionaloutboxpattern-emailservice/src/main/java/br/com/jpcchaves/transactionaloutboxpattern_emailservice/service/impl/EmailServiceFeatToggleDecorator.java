package br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.impl;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.config.FeatureFlagEmailConfig;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.IEmailService;
import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto.EmailSentDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Slf4j
@Primary
@Service
@RequiredArgsConstructor
public class EmailServiceFeatToggleDecorator implements IEmailService {

    @Qualifier(value = "mailtrapEmailServiceImpl")
    private final IEmailService emailService;

    private final FeatureFlagEmailConfig emailConfig;

    @Override
    public void sendEmail(String eventId, EmailSentDTO emailSentDTO) {
        log.info("[EmailServiceFeatToggleDecorator] Feature flag enableEmailService: {}", emailConfig.getEnableEmailService());

        if (!emailConfig.getEnableEmailService()) {
            log.info("[EmailServiceFeatToggleDecorator] Email service is disabled. Skipping email sending.");
            return;
        }

        emailService.sendEmail(eventId, emailSentDTO);
    }
}
