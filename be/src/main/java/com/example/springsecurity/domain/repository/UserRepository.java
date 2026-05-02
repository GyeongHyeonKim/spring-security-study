package com.example.springsecurity.domain.repository;

import com.example.springsecurity.domain.entity.AuthProvider;
import com.example.springsecurity.domain.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByProviderAndProviderId(AuthProvider provider, String providerId);
}
