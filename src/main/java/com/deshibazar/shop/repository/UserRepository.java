package com.deshibazar.shop.repository;

import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    Optional<User> findByUsername(String username);

    Optional<User> findByGoogleId(String googleId);

    boolean existsByPasswordHash(String passwordHash);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByUsername(String username);

    long countByRole(Role role);

    Page<User> findByRoleOrderByIdDesc(Role role, Pageable pageable);
}
