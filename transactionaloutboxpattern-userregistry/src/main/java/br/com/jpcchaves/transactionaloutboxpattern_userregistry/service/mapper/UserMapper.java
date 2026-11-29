package br.com.jpcchaves.transactionaloutboxpattern_userregistry.service.mapper;

import br.com.jpcchaves.transactionaloutboxpattern_userregistry.controller.dto.CreateUserRequestDTO;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.model.UserModel;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.model.UsersOutboxModel;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.model.enums.UsersOutboxStatus;
import br.com.jpcchaves.transactionaloutboxpattern_userregistry.service.dto.UserOutboxEventDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tools.jackson.databind.ObjectMapper;

import static org.mapstruct.MappingConstants.ComponentModel.SPRING;

@Mapper(componentModel = SPRING, imports = UsersOutboxStatus.class)
public interface UserMapper {

    @Mapping(source = "password", target = "password", ignore = true)
    UserModel toUserModel(CreateUserRequestDTO requestDTO);

    @Mapping(target = "status", expression = "java(UsersOutboxStatus.PENDING)")
    @Mapping(target = "payload", expression = "java(toPayload(eventDTO))")
    @Mapping(target = "id", ignore = true)
    UsersOutboxModel toUsersOutboxModel(UserModel userModel, UserOutboxEventDTO eventDTO);

    UserOutboxEventDTO toUserOutboxEventDTO(UserModel userModel);

    default String toPayload(UserOutboxEventDTO eventDTO) {
        try {
            return new ObjectMapper().writeValueAsString(eventDTO);
        } catch (Exception e) {
            throw new RuntimeException("Error converting UserOutboxEventDTO to JSON", e);
        }
    }
}
