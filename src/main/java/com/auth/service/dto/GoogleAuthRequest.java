package com.auth.service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GoogleAuthRequest {
    
    @NotBlank(message = "Google ID token is required")
    private String idToken;
    
    // Optional: can be provided by frontend
    private String email;
    private String firstName;
    private String lastName;
    private String picture;
}
