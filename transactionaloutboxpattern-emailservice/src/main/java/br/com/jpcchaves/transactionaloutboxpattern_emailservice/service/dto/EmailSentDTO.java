package br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailSentDTO {

    private String recipientEmail;
    private String recipientName;
    private String senderEmail;
    private String senderNamer;
    private String subject;
    private String templateUuid;
    private Map<String, Object> templateVariables;
}
