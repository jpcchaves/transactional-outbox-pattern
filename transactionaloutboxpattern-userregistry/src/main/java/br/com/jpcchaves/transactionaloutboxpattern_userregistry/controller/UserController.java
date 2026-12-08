package br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller;

import br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto.CreateUserRequestDTO;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto.UserCreatedSuccessResponseDTO;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.service.IUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.HttpStatus.CREATED;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
public class UserController {

    private final IUserService userService;

    @PostMapping
    public ResponseEntity<UserCreatedSuccessResponseDTO> createUser(@Valid @RequestBody CreateUserRequestDTO requestDTO) {
        log.info("[UserController] Received request to create user: firstName: {}", requestDTO.getFirstName());
        userService.createUser(requestDTO);
        log.info("[UserController] User created successfully: firstName: {}", requestDTO.getFirstName());
        return ResponseEntity.status(CREATED)
                .body(new UserCreatedSuccessResponseDTO("User created successfully"));
    }
}
