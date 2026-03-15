package com.auth.service.controller;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UserProfileResponseTest {

    @Test
    void shouldBuildUserProfileResponseWithAllFields() {
        // When
        UserController.UserProfileResponse response = UserController.UserProfileResponse.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .fullName("Test User")
                .role("SELLER")
                .enabled(true)
                .createdAt(LocalDateTime.of(2024, 1, 1, 10, 0))
                .lastLoginAt(LocalDateTime.of(2024, 6, 15, 14, 30))
                .build();

        // Then
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getFirstName()).isEqualTo("Test");
        assertThat(response.getLastName()).isEqualTo("User");
        assertThat(response.getFullName()).isEqualTo("Test User");
        assertThat(response.getRole()).isEqualTo("SELLER");
        assertThat(response.getEnabled()).isTrue();
        assertThat(response.getCreatedAt()).isEqualTo(LocalDateTime.of(2024, 1, 1, 10, 0));
        assertThat(response.getLastLoginAt()).isEqualTo(LocalDateTime.of(2024, 6, 15, 14, 30));
    }

    @Test
    void shouldBuildUserProfileResponseWithMinimalFields() {
        // When
        UserController.UserProfileResponse response = UserController.UserProfileResponse.builder()
                .id(1L)
                .email("test@example.com")
                .build();

        // Then
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getFirstName()).isNull();
        assertThat(response.getLastName()).isNull();
    }

    @Test
    void shouldChainBuilderMethods() {
        // When
        UserController.UserProfileResponse.Builder builder = UserController.UserProfileResponse.builder();
        UserController.UserProfileResponse response = builder
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .fullName("Test User")
                .role("SELLER")
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .lastLoginAt(LocalDateTime.now())
                .build();

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("test@example.com");
    }
}
