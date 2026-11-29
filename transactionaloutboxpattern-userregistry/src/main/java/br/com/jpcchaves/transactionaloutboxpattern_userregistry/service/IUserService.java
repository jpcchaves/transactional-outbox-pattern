package br.com.jpcchaves.transactionaloutboxpattern_userregistry.service;

import br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto.CreateUserRequestDTO;

public interface IUserService {

    void createUser(CreateUserRequestDTO requestDTO);
}
