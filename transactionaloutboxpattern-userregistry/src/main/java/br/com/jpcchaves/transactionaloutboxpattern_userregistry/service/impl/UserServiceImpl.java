package br.com.jpcchaves.transactionaloutboxpattern_userregistry.service.impl;

import br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto.CreateUserRequestDTO;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.repository.UserOutboxRepository;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.repository.UserRepository;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.service.IUserService;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.service.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final UserOutboxRepository userOutboxRepository;

    @Override
    @Transactional
    public void createUser(CreateUserRequestDTO requestDTO) {
        var userModel = userMapper.toUserModel(requestDTO);

        userModel.setPassword(passwordEncoder.encode(requestDTO.getPassword()));

        userModel = userRepository.save(userModel);

        var outboxUser = userMapper.toUsersOutboxModel(userModel, userMapper.toUserOutboxEventDTO(userModel));
        outboxUser.setUser(userModel);

        userOutboxRepository.save(outboxUser);
    }
}
