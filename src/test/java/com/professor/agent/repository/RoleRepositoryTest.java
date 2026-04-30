package com.professor.agent.repository;

import com.professor.agent.model.entity.ERole;
import com.professor.agent.model.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class RoleRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void findByName_shouldReturnRole_whenExists() {
        Role roleUser = Role.builder().name(ERole.ROLE_USER).build();
        entityManager.persist(roleUser);
        entityManager.flush();

        Optional<Role> foundRole = roleRepository.findByName(ERole.ROLE_USER);
        assertThat(foundRole).isPresent();
        assertThat(foundRole.get().getName()).isEqualTo(ERole.ROLE_USER);
    }

    @Test
    void findByName_shouldReturnEmpty_whenNotExists() {
        Optional<Role> foundRole = roleRepository.findByName(ERole.ROLE_ADMIN);
        assertThat(foundRole).isNotPresent();
    }
}
