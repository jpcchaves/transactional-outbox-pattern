package br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto;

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
public class UserCreatedSuccessResponseDTO {
    private String message;
}




