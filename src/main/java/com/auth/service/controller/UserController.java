package com.auth.service.controller;

import com.auth.service.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class UserController {
    
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getCurrentUser(Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        
        UserProfileResponse response = UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .enabled(user.getEnabled())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
                
        return ResponseEntity.ok(response);
    }
    
    public static class UserProfileResponse {
        private Long id;
        private String email;
        private String firstName;
        private String lastName;
        private String fullName;
        private String role;
        private Boolean enabled;
        private java.time.LocalDateTime createdAt;
        private java.time.LocalDateTime lastLoginAt;
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private Long id;
            private String email;
            private String firstName;
            private String lastName;
            private String fullName;
            private String role;
            private Boolean enabled;
            private java.time.LocalDateTime createdAt;
            private java.time.LocalDateTime lastLoginAt;
            
            public Builder id(Long id) { this.id = id; return this; }
            public Builder email(String email) { this.email = email; return this; }
            public Builder firstName(String firstName) { this.firstName = firstName; return this; }
            public Builder lastName(String lastName) { this.lastName = lastName; return this; }
            public Builder fullName(String fullName) { this.fullName = fullName; return this; }
            public Builder role(String role) { this.role = role; return this; }
            public Builder enabled(Boolean enabled) { this.enabled = enabled; return this; }
            public Builder createdAt(java.time.LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
            public Builder lastLoginAt(java.time.LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; return this; }
            
            public UserProfileResponse build() {
                UserProfileResponse response = new UserProfileResponse();
                response.id = this.id;
                response.email = this.email;
                response.firstName = this.firstName;
                response.lastName = this.lastName;
                response.fullName = this.fullName;
                response.role = this.role;
                response.enabled = this.enabled;
                response.createdAt = this.createdAt;
                response.lastLoginAt = this.lastLoginAt;
                return response;
            }
        }
        
        // Getters
        public Long getId() { return id; }
        public String getEmail() { return email; }
        public String getFirstName() { return firstName; }
        public String getLastName() { return lastName; }
        public String getFullName() { return fullName; }
        public String getRole() { return role; }
        public Boolean getEnabled() { return enabled; }
        public java.time.LocalDateTime getCreatedAt() { return createdAt; }
        public java.time.LocalDateTime getLastLoginAt() { return lastLoginAt; }
    }
}
