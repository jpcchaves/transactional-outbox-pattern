package br.com.jpcchaves.transactionaloutboxpattern_emailservice.config;

import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class ObjectMapperConfig {

    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
