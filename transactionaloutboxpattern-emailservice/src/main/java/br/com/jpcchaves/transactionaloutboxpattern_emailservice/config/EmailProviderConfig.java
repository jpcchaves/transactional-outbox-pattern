package br.com.jpcchaves.transactionaloutboxpattern_emailservice.config;

import io.mailtrap.client.MailtrapClient;
import io.mailtrap.config.MailtrapConfig;
import io.mailtrap.factory.MailtrapClientFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class EmailProviderConfig {

    private final ExternalEmailServiceConfigProperties externalEmailServiceConfigProperties;

    @Bean
    public MailtrapClient mailtrapConfig() {
        log.info("[{}] Configuring MailtrapClient...", this.getClass().getSimpleName());

        MailtrapConfig config = new MailtrapConfig.Builder()
                .token(externalEmailServiceConfigProperties.getApiKey())
                .build();

        return MailtrapClientFactory.createMailtrapClient(config);
    }
}
