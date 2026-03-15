package com.auth.service.controller;

import com.auth.service.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UserControllerUnitTest {

    private UserController userController;
    private User testUser;

    @BeforeEach
    void setUp() {
        userController = new UserController();
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .password("encodedPassword")
                .role(User.Role.SELLER)
                .enabled(true)
                .emailVerified(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .createdAt(LocalDateTime.of(2024, 1, 1, 10, 0))
                .lastLoginAt(LocalDateTime.of(2024, 6, 15, 14, 30))
                .build();
    }

    @Test
    void shouldGetCurrentUser() {
        // Given
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                testUser, null, testUser.getAuthorities());

        // When
        ResponseEntity<UserController.UserProfileResponse> response =
                userController.getCurrentUser(authentication);

        // Then
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(1L);
        assertThat(response.getBody().getEmail()).isEqualTo("test@example.com");
        assertThat(response.getBody().getFirstName()).isEqualTo("Test");
        assertThat(response.getBody().getLastName()).isEqualTo("User");
        assertThat(response.getBody().getFullName()).isEqualTo("Test User");
        assertThat(response.getBody().getRole()).isEqualTo("SELLER");
        assertThat(response.getBody().getEnabled()).isTrue();
        assertThat(response.getBody().getCreatedAt()).isEqualTo(LocalDateTime.of(2024, 1, 1, 10, 0));
        assertThat(response.getBody().getLastLoginAt()).isEqualTo(LocalDateTime.of(2024, 6, 15, 14, 30));
    }

    @Test
    void shouldGetCurrentUserWithNullOptionalFields() {
        // Given
        User minimalUser = User.builder()
                .id(2L)
                .email("minimal@example.com")
                .role(User.Role.SUPPLIER)
                .enabled(false)
                .build();
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                minimalUser, null, minimalUser.getAuthorities());

        // When
        ResponseEntity<UserController.UserProfileResponse> response =
                userController.getCurrentUser(authentication);

        // Then
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(2L);
        assertThat(response.getBody().getEmail()).isEqualTo("minimal@example.com");
        assertThat(response.getBody().getFirstName()).isNull();
        assertThat(response.getBody().getLastName()).isNull();
        assertThat(response.getBody().getRole()).isEqualTo("SUPPLIER");
        assertThat(response.getBody().getEnabled()).isFalse();
    }
}
