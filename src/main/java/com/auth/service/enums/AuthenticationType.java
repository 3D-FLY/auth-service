package com.auth.service.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AuthenticationType {
    EMAIL_PASSWORD("EMAIL_PASSWORD", "Email & Password Authentication"),
    GOOGLE("GOOGLE", "Google OAuth Authentication"),
    FACEBOOK("FACEBOOK", "Facebook OAuth Authentication"),
    GITHUB("GITHUB", "GitHub OAuth Authentication");
    
    private final String code;
    private final String description;
    
    public static AuthenticationType fromCode(String code) {
        for (AuthenticationType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown authentication type: " + code);
    }
}
