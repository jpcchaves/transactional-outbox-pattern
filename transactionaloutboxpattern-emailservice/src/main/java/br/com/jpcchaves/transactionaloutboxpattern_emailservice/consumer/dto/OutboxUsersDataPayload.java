package br.com.jpcchaves.transactionaloutboxpattern_emailservice.consumer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class OutboxUsersDataPayload {
    private String cpf;
    private String email;
    private String firstName;
    private String lastName;
}
