package com.professor.agent.repository;

import com.professor.agent.model.entity.ERole;
import com.professor.agent.model.entity.Role;
import com.professor.agent.model.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private User user;
    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = Role.builder().name(ERole.ROLE_USER).build();
        entityManager.persist(userRole);
        entityManager.flush();

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);

        user = User.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password")
                .roles(roles)
                .build();
        entityManager.persist(user);
        entityManager.flush();
    }

    @Test
    void findByUsername_shouldReturnUser_whenExists() {
        Optional<User> foundUser = userRepository.findByUsername("testuser");
        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getUsername()).isEqualTo("testuser");
    }

    @Test
    void findByUsername_shouldReturnEmpty_whenNotExists() {
        Optional<User> foundUser = userRepository.findByUsername("nonexistent");
        assertThat(foundUser).isNotPresent();
    }

    @Test
    void existsByUsername_shouldReturnTrue_whenExists() {
        Boolean exists = userRepository.existsByUsername("testuser");
        assertThat(exists).isTrue();
    }

    @Test
    void existsByUsername_shouldReturnFalse_whenNotExists() {
        Boolean exists = userRepository.existsByUsername("nonexistent");
        assertThat(exists).isFalse();
    }

    @Test
    void existsByEmail_shouldReturnTrue_whenExists() {
        Boolean exists = userRepository.existsByEmail("test@example.com");
        assertThat(exists).isTrue();
    }

    @Test
    void existsByEmail_shouldReturnFalse_whenNotExists() {
        Boolean exists = userRepository.existsByEmail("nonexistent@example.com");
        assertThat(exists).isFalse();
    }
}
