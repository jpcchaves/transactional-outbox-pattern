package br.com.jpcchaves.transactionaloutboxpattern_emailservice.service;

import br.com.jpcchaves.transactionaloutboxpattern_emailservice.service.dto.EmailSentDTO;

public interface IEmailService {

    void sendEmail(String eventId, EmailSentDTO emailSentDTO);
}
