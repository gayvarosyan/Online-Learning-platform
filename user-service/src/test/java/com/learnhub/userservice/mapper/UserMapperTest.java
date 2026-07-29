package com.learnhub.userservice.mapper;

import com.learnhub.userservice.dto.UserRequest;
import com.learnhub.userservice.dto.UserResponse;
import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.entity.User;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    private final UserMapper mapper = Mappers.getMapper(UserMapper.class);

    @Test
    void toEntity_mapsAllRequestFieldsExceptRole() {
        UserRequest request = new UserRequest("janedoe", "jane@learnhub.com", "Jane Doe", "secret123", Role.INSTRUCTOR);

        User entity = mapper.toEntity(request);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getUsername()).isEqualTo("janedoe");
        assertThat(entity.getEmail()).isEqualTo("jane@learnhub.com");
        assertThat(entity.getPassword()).isNull();

        assertThat(entity.getRole()).isNull();
    }

    @Test
    void toResponse_mapsAllEntityFields() {
        Instant now = Instant.now();
        User entity = User.builder()
                .id(5L)
                .username("janedoe")
                .email("jane@learnhub.com")
                .fullName("Jane Doe")
                .role(Role.INSTRUCTOR)
                .createdAt(now)
                .build();

        UserResponse response = mapper.toResponse(entity);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.username()).isEqualTo("janedoe");
        assertThat(response.createdAt()).isEqualTo(now);
    }
}
