package br.com.jpcchaves.transactionaloutboxpattern_emailservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties("external-services.email-provider")
public class ExternalEmailServiceConfigProperties {

    private String apiKey;
}
