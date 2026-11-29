package br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.br.CPF;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequestDTO {

    @NotBlank(message = "O campo 'nome' é obrigatório")
    private String firstName;

    @NotBlank(message = "O campo 'sobrenome' é obrigatório")
    private String lastName;

    @Email(message = "Email inválido")
    @NotBlank(message = "O campo 'email' é obrigatório")
    private String email;

    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres")
    @NotBlank(message = "O campo 'senha' é obrigatório")
    private String password;

    @CPF(message = "CPF inválido")
    @NotBlank(message = "O campo 'CPF' é obrigatório")
    @Pattern(
            regexp = "^[0-9]{11}$",
            message = "CPF deve conter apenas 11 dígitos"
    )
    private String cpf;

}
