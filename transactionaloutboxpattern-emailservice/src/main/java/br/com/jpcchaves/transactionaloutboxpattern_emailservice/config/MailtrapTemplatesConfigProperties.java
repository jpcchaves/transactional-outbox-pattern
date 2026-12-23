package br.com.jpcchaves.transactionaloutboxpattern_emailservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties("mailtrap.templates")
public class MailtrapTemplatesConfigProperties {

    private String welcomeEmailTemplateUuid;
    private String senderEmail;
}
