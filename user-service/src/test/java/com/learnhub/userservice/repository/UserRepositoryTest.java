package com.learnhub.userservice.repository;

import com.learnhub.userservice.entity.Role;
import com.learnhub.userservice.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void existsByUsernameAndEmail_reflectPersistedState() {
        User user = User.builder()
                .username("johndoe")
                .email("john@learnhub.com")
                .fullName("John Doe")
                .password("hashed")
                .role(Role.STUDENT)
                .build();
        userRepository.save(user);

        assertThat(userRepository.existsByUsername("johndoe")).isTrue();
        assertThat(userRepository.existsByEmail("john@learnhub.com")).isTrue();
        assertThat(userRepository.existsByUsername("missing")).isFalse();
        assertThat(userRepository.findByUsername("johndoe")).isPresent();
        assertThat(userRepository.findByUsername("missing")).isEmpty();
    }

    @Test
    void findByRoleNot_excludesAdministrators() {
        userRepository.save(User.builder().username("student").email("s@learnhub.com").fullName("Student")
                .password("hashed").role(Role.STUDENT).build());
        userRepository.save(User.builder().username("teacher").email("t@learnhub.com").fullName("Teacher")
                .password("hashed").role(Role.INSTRUCTOR).build());
        userRepository.save(User.builder().username("admin").email("a@learnhub.com").fullName("Admin")
                .password("hashed").role(Role.ADMIN).build());

        assertThat(userRepository.findByRoleNot(Role.ADMIN))
                .extracting(User::getUsername)
                .containsExactlyInAnyOrder("student", "teacher");
    }
}
