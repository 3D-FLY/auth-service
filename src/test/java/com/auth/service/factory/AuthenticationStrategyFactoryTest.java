package com.auth.service.factory;

import com.auth.service.enums.AuthenticationType;
import com.auth.service.strategy.AuthenticationStrategy;
import com.auth.service.strategy.impl.EmailPasswordAuthenticationStrategy;
import com.auth.service.strategy.impl.GoogleAuthenticationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationStrategyFactoryTest {

    private AuthenticationStrategyFactory factory;
    private AuthenticationStrategy emailPasswordStrategy;
    private AuthenticationStrategy googleStrategy;

    @BeforeEach
    void setUp() {
        // Create mock strategies
        emailPasswordStrategy = mock(EmailPasswordAuthenticationStrategy.class);
        googleStrategy = mock(GoogleAuthenticationStrategy.class);

        // Setup email password strategy
        when(emailPasswordStrategy.getAuthenticationType()).thenReturn(AuthenticationType.EMAIL_PASSWORD);
        when(emailPasswordStrategy.getDisplayName()).thenReturn("Email/Password authentication");
        when(emailPasswordStrategy.supportsEmailVerification()).thenReturn(true);
        when(emailPasswordStrategy.requiresAdditionalSetup()).thenReturn(false);

        // Setup Google strategy
        when(googleStrategy.getAuthenticationType()).thenReturn(AuthenticationType.GOOGLE);
        when(googleStrategy.getDisplayName()).thenReturn("Google OAuth");
        when(googleStrategy.supportsEmailVerification()).thenReturn(false);
        when(googleStrategy.requiresAdditionalSetup()).thenReturn(false);

        // Create factory with strategies
        List<AuthenticationStrategy> strategies = Arrays.asList(emailPasswordStrategy, googleStrategy);
        factory = new AuthenticationStrategyFactory(strategies);
    }

    @Test
    void shouldRegisterAllStrategies() {
        // When
        Map<AuthenticationType, AuthenticationStrategy> allStrategies = factory.getAllStrategies();

        // Then
        assertThat(allStrategies).hasSize(2);
        assertThat(allStrategies).containsKeys(
                AuthenticationType.EMAIL_PASSWORD,
                AuthenticationType.GOOGLE
        );
    }

    @Test
    void shouldGetStrategyByType() {
        // When
        AuthenticationStrategy strategy = factory.getStrategy(AuthenticationType.EMAIL_PASSWORD);

        // Then
        assertThat(strategy).isEqualTo(emailPasswordStrategy);
        assertThat(strategy.getAuthenticationType()).isEqualTo(AuthenticationType.EMAIL_PASSWORD);
    }

    @Test
    void shouldGetGoogleStrategyByType() {
        // When
        AuthenticationStrategy strategy = factory.getStrategy(AuthenticationType.GOOGLE);

        // Then
        assertThat(strategy).isEqualTo(googleStrategy);
        assertThat(strategy.getAuthenticationType()).isEqualTo(AuthenticationType.GOOGLE);
    }

    @Test
    void shouldGetStrategyByCode() {
        // When
        AuthenticationStrategy strategy = factory.getStrategy("EMAIL_PASSWORD");

        // Then
        assertThat(strategy).isEqualTo(emailPasswordStrategy);
    }

    @Test
    void shouldGetGoogleStrategyByCode() {
        // When
        AuthenticationStrategy strategy = factory.getStrategy("GOOGLE");

        // Then
        assertThat(strategy).isEqualTo(googleStrategy);
    }

    @Test
    void shouldThrowExceptionForUnsupportedType() {
        // When/Then
        assertThatThrownBy(() -> factory.getStrategy((AuthenticationType) null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No authentication strategy found for type");
    }

    @Test
    void shouldCheckIfTypeIsSupported() {
        // When
        boolean emailSupported = factory.isSupported(AuthenticationType.EMAIL_PASSWORD);
        boolean googleSupported = factory.isSupported(AuthenticationType.GOOGLE);

        // Then
        assertThat(emailSupported).isTrue();
        assertThat(googleSupported).isTrue();
    }

    @Test
    void shouldReturnFalseForUnsupportedType() {
        // When
        boolean supported = factory.isSupported(null);

        // Then
        assertThat(supported).isFalse();
    }

    @Test
    void shouldGetAllStrategiesAsDefensiveCopy() {
        // When
        Map<AuthenticationType, AuthenticationStrategy> strategies1 = factory.getAllStrategies();
        Map<AuthenticationType, AuthenticationStrategy> strategies2 = factory.getAllStrategies();

        // Then
        assertThat(strategies1).isNotSameAs(strategies2);
        assertThat(strategies1).isEqualTo(strategies2);
    }

    @Test
    void shouldNotAffectFactoryWhenModifyingReturnedMap() {
        // Given
        Map<AuthenticationType, AuthenticationStrategy> strategies = factory.getAllStrategies();

        // When
        strategies.clear();

        // Then
        assertThat(factory.getAllStrategies()).hasSize(2);
    }

    @Test
    void shouldGetAvailableAuthTypes() {
        // When
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes =
                factory.getAvailableAuthTypes();

        // Then
        assertThat(authTypes).hasSize(2);
        assertThat(authTypes).containsKeys(
                AuthenticationType.EMAIL_PASSWORD,
                AuthenticationType.GOOGLE
        );
    }

    @Test
    void shouldBuildAuthenticationInfoCorrectlyForEmailPassword() {
        // When
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes =
                factory.getAvailableAuthTypes();
        AuthenticationStrategyFactory.AuthenticationInfo info = authTypes.get(AuthenticationType.EMAIL_PASSWORD);

        // Then
        assertThat(info).isNotNull();
        assertThat(info.getType()).isEqualTo(AuthenticationType.EMAIL_PASSWORD);
        assertThat(info.getDisplayName()).isEqualTo("Email/Password authentication");
        assertThat(info.isSupportsEmailVerification()).isTrue();
        assertThat(info.isRequiresAdditionalSetup()).isFalse();
        assertThat(info.isAvailable()).isTrue();
    }

    @Test
    void shouldBuildAuthenticationInfoCorrectlyForGoogle() {
        // When
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes =
                factory.getAvailableAuthTypes();
        AuthenticationStrategyFactory.AuthenticationInfo info = authTypes.get(AuthenticationType.GOOGLE);

        // Then
        assertThat(info).isNotNull();
        assertThat(info.getType()).isEqualTo(AuthenticationType.GOOGLE);
        assertThat(info.getDisplayName()).isEqualTo("Google OAuth");
        assertThat(info.isSupportsEmailVerification()).isFalse();
        assertThat(info.isRequiresAdditionalSetup()).isFalse();
        assertThat(info.isAvailable()).isTrue();
    }

    @Test
    void shouldMarkStrategyAsUnavailableWhenRequiresSetup() {
        // Given
        when(googleStrategy.requiresAdditionalSetup()).thenReturn(true);

        // When
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes =
                factory.getAvailableAuthTypes();
        AuthenticationStrategyFactory.AuthenticationInfo info = authTypes.get(AuthenticationType.GOOGLE);

        // Then
        assertThat(info.isRequiresAdditionalSetup()).isTrue();
        assertThat(info.isAvailable()).isFalse();
    }

    @Test
    void shouldHandleEmptyStrategyList() {
        // Given
        List<AuthenticationStrategy> emptyList = Arrays.asList();
        AuthenticationStrategyFactory emptyFactory = new AuthenticationStrategyFactory(emptyList);

        // When
        Map<AuthenticationType, AuthenticationStrategy> strategies = emptyFactory.getAllStrategies();

        // Then
        assertThat(strategies).isEmpty();
    }

    @Test
    void shouldHandleSingleStrategy() {
        // Given
        List<AuthenticationStrategy> singleStrategy = Arrays.asList(emailPasswordStrategy);
        AuthenticationStrategyFactory singleFactory = new AuthenticationStrategyFactory(singleStrategy);

        // When
        AuthenticationStrategy strategy = singleFactory.getStrategy(AuthenticationType.EMAIL_PASSWORD);

        // Then
        assertThat(strategy).isEqualTo(emailPasswordStrategy);
    }

    @Test
    void shouldThrowExceptionWhenGettingNonExistentStrategyByCode() {
        // When/Then
        assertThatThrownBy(() -> factory.getStrategy("NONEXISTENT"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // Test AuthenticationInfo Builder

    @Test
    void shouldBuildAuthenticationInfoWithAllFields() {
        // When
        AuthenticationStrategyFactory.AuthenticationInfo info =
                AuthenticationStrategyFactory.AuthenticationInfo.builder()
                        .type(AuthenticationType.EMAIL_PASSWORD)
                        .displayName("Test Auth")
                        .supportsEmailVerification(true)
                        .requiresAdditionalSetup(false)
                        .available(true)
                        .build();

        // Then
        assertThat(info.getType()).isEqualTo(AuthenticationType.EMAIL_PASSWORD);
        assertThat(info.getDisplayName()).isEqualTo("Test Auth");
        assertThat(info.isSupportsEmailVerification()).isTrue();
        assertThat(info.isRequiresAdditionalSetup()).isFalse();
        assertThat(info.isAvailable()).isTrue();
    }

    @Test
    void shouldBuildAuthenticationInfoWithDefaultValues() {
        // When
        AuthenticationStrategyFactory.AuthenticationInfo info =
                AuthenticationStrategyFactory.AuthenticationInfo.builder()
                        .build();

        // Then
        assertThat(info.getType()).isNull();
        assertThat(info.getDisplayName()).isNull();
        assertThat(info.isSupportsEmailVerification()).isFalse();
        assertThat(info.isRequiresAdditionalSetup()).isFalse();
        assertThat(info.isAvailable()).isFalse();
    }

    @Test
    void shouldCreateAuthenticationInfoWithNoArgsConstructor() {
        // When
        AuthenticationStrategyFactory.AuthenticationInfo info =
                new AuthenticationStrategyFactory.AuthenticationInfo();

        // Then
        assertThat(info).isNotNull();
        assertThat(info.getType()).isNull();
        assertThat(info.getDisplayName()).isNull();
    }

    @Test
    void shouldCreateAuthenticationInfoWithAllArgsConstructor() {
        // When
        AuthenticationStrategyFactory.AuthenticationInfo info =
                new AuthenticationStrategyFactory.AuthenticationInfo(
                        AuthenticationType.GOOGLE,
                        "Google Auth",
                        false,
                        false,
                        true
                );

        // Then
        assertThat(info.getType()).isEqualTo(AuthenticationType.GOOGLE);
        assertThat(info.getDisplayName()).isEqualTo("Google Auth");
        assertThat(info.isSupportsEmailVerification()).isFalse();
        assertThat(info.isRequiresAdditionalSetup()).isFalse();
        assertThat(info.isAvailable()).isTrue();
    }

    @Test
    void shouldSetAndGetAuthenticationInfoFields() {
        // Given
        AuthenticationStrategyFactory.AuthenticationInfo info =
                new AuthenticationStrategyFactory.AuthenticationInfo();

        // When
        info.setType(AuthenticationType.EMAIL_PASSWORD);
        info.setDisplayName("Email Auth");
        info.setSupportsEmailVerification(true);
        info.setRequiresAdditionalSetup(false);
        info.setAvailable(true);

        // Then
        assertThat(info.getType()).isEqualTo(AuthenticationType.EMAIL_PASSWORD);
        assertThat(info.getDisplayName()).isEqualTo("Email Auth");
        assertThat(info.isSupportsEmailVerification()).isTrue();
        assertThat(info.isRequiresAdditionalSetup()).isFalse();
        assertThat(info.isAvailable()).isTrue();
    }
}
