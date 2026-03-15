package com.auth.service.strategy.impl;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for GoogleAuthenticationStrategy.GoogleUserInfo POJO
 * This tests the Lombok-generated methods to achieve coverage
 */
class GoogleUserInfoTest {

    // Get the GoogleUserInfo class via reflection since it's private
    private Class<?> getGoogleUserInfoClass() throws ClassNotFoundException {
        return Class.forName("com.auth.service.strategy.impl.GoogleAuthenticationStrategy$GoogleUserInfo");
    }

    @Test
    void shouldCreateWithBuilder() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder = builderMethod.invoke(null);

        // When
        Class<?> builderClass = builder.getClass();
        builderClass.getMethod("email", String.class).invoke(builder, "test@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder, "Test");
        builderClass.getMethod("lastName", String.class).invoke(builder, "User");
        builderClass.getMethod("picture", String.class).invoke(builder, "https://example.com/pic.jpg");
        builderClass.getMethod("googleId", String.class).invoke(builder, "google123");
        builderClass.getMethod("emailVerified", boolean.class).invoke(builder, true);

        Object userInfo = builderClass.getMethod("build").invoke(builder);

        // Then
        assertThat(userInfo).isNotNull();
        assertThat(userInfoClass.getMethod("getEmail").invoke(userInfo)).isEqualTo("test@example.com");
        assertThat(userInfoClass.getMethod("getFirstName").invoke(userInfo)).isEqualTo("Test");
        assertThat(userInfoClass.getMethod("getLastName").invoke(userInfo)).isEqualTo("User");
        assertThat(userInfoClass.getMethod("getPicture").invoke(userInfo)).isEqualTo("https://example.com/pic.jpg");
        assertThat(userInfoClass.getMethod("getGoogleId").invoke(userInfo)).isEqualTo("google123");
        assertThat(userInfoClass.getMethod("isEmailVerified").invoke(userInfo)).isEqualTo(true);
    }

    @Test
    void shouldCreateWithNoArgsConstructor() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);

        // When
        Object userInfo = constructor.newInstance();

        // Then
        assertThat(userInfo).isNotNull();
        assertThat(userInfoClass.getMethod("getEmail").invoke(userInfo)).isNull();
        assertThat(userInfoClass.getMethod("getFirstName").invoke(userInfo)).isNull();
        assertThat(userInfoClass.getMethod("getLastName").invoke(userInfo)).isNull();
    }

    @Test
    void shouldCreateWithAllArgsConstructor() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor(
                String.class, String.class, String.class, String.class, String.class, boolean.class);
        constructor.setAccessible(true);

        // When
        Object userInfo = constructor.newInstance(
                "test@example.com", "Test", "User", "https://pic.jpg", "google123", true);

        // Then
        assertThat(userInfo).isNotNull();
        assertThat(userInfoClass.getMethod("getEmail").invoke(userInfo)).isEqualTo("test@example.com");
        assertThat(userInfoClass.getMethod("getFirstName").invoke(userInfo)).isEqualTo("Test");
    }

    @Test
    void shouldSetAndGetEmail() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo = constructor.newInstance();

        // When
        userInfoClass.getMethod("setEmail", String.class).invoke(userInfo, "new@example.com");

        // Then
        assertThat(userInfoClass.getMethod("getEmail").invoke(userInfo)).isEqualTo("new@example.com");
    }

    @Test
    void shouldSetAndGetFirstName() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo = constructor.newInstance();

        // When
        userInfoClass.getMethod("setFirstName", String.class).invoke(userInfo, "John");

        // Then
        assertThat(userInfoClass.getMethod("getFirstName").invoke(userInfo)).isEqualTo("John");
    }

    @Test
    void shouldSetAndGetLastName() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo = constructor.newInstance();

        // When
        userInfoClass.getMethod("setLastName", String.class).invoke(userInfo, "Doe");

        // Then
        assertThat(userInfoClass.getMethod("getLastName").invoke(userInfo)).isEqualTo("Doe");
    }

    @Test
    void shouldSetAndGetPicture() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo = constructor.newInstance();

        // When
        userInfoClass.getMethod("setPicture", String.class).invoke(userInfo, "https://new-pic.jpg");

        // Then
        assertThat(userInfoClass.getMethod("getPicture").invoke(userInfo)).isEqualTo("https://new-pic.jpg");
    }

    @Test
    void shouldSetAndGetGoogleId() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo = constructor.newInstance();

        // When
        userInfoClass.getMethod("setGoogleId", String.class).invoke(userInfo, "newGoogleId");

        // Then
        assertThat(userInfoClass.getMethod("getGoogleId").invoke(userInfo)).isEqualTo("newGoogleId");
    }

    @Test
    void shouldSetAndGetEmailVerified() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo = constructor.newInstance();

        // When
        userInfoClass.getMethod("setEmailVerified", boolean.class).invoke(userInfo, true);

        // Then
        assertThat(userInfoClass.getMethod("isEmailVerified").invoke(userInfo)).isEqualTo(true);
    }

    @Test
    void shouldTestEquals() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder1 = builderMethod.invoke(null);
        Object builder2 = builderMethod.invoke(null);

        Class<?> builderClass = builder1.getClass();
        builderClass.getMethod("email", String.class).invoke(builder1, "test@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder1, "Test");
        builderClass.getMethod("email", String.class).invoke(builder2, "test@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder2, "Test");

        Object userInfo1 = builderClass.getMethod("build").invoke(builder1);
        Object userInfo2 = builderClass.getMethod("build").invoke(builder2);

        // When/Then
        assertThat(userInfo1.equals(userInfo2)).isTrue();
        assertThat(userInfo1.equals(userInfo1)).isTrue();
        assertThat(userInfo1.equals(null)).isFalse();
        assertThat(userInfo1.equals("different type")).isFalse();
    }

    @Test
    void shouldTestNotEquals() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder1 = builderMethod.invoke(null);
        Object builder2 = builderMethod.invoke(null);

        Class<?> builderClass = builder1.getClass();
        builderClass.getMethod("email", String.class).invoke(builder1, "test1@example.com");
        builderClass.getMethod("email", String.class).invoke(builder2, "test2@example.com");

        Object userInfo1 = builderClass.getMethod("build").invoke(builder1);
        Object userInfo2 = builderClass.getMethod("build").invoke(builder2);

        // When/Then
        assertThat(userInfo1.equals(userInfo2)).isFalse();
    }

    @Test
    void shouldTestHashCode() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder1 = builderMethod.invoke(null);
        Object builder2 = builderMethod.invoke(null);

        Class<?> builderClass = builder1.getClass();
        builderClass.getMethod("email", String.class).invoke(builder1, "test@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder1, "Test");
        builderClass.getMethod("email", String.class).invoke(builder2, "test@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder2, "Test");

        Object userInfo1 = builderClass.getMethod("build").invoke(builder1);
        Object userInfo2 = builderClass.getMethod("build").invoke(builder2);

        // When/Then
        assertThat(userInfo1.hashCode()).isEqualTo(userInfo2.hashCode());
    }

    @Test
    void shouldTestToString() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder = builderMethod.invoke(null);

        Class<?> builderClass = builder.getClass();
        builderClass.getMethod("email", String.class).invoke(builder, "test@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder, "Test");

        Object userInfo = builderClass.getMethod("build").invoke(builder);

        // When
        String result = userInfo.toString();

        // Then
        assertThat(result).contains("test@example.com");
        assertThat(result).contains("Test");
    }

    @Test
    void shouldTestCanEqual() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Constructor<?> constructor = userInfoClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object userInfo1 = constructor.newInstance();
        Object userInfo2 = constructor.newInstance();

        // When - Test canEqual method used by Lombok
        Method canEqualMethod = userInfoClass.getDeclaredMethod("canEqual", Object.class);
        canEqualMethod.setAccessible(true);
        boolean result1 = (boolean) canEqualMethod.invoke(userInfo1, userInfo2);
        boolean result2 = (boolean) canEqualMethod.invoke(userInfo1, "not same type");

        // Then
        assertThat(result1).isTrue();
        assertThat(result2).isFalse();
    }

    @Test
    void shouldBuildWithMinimalFields() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder = builderMethod.invoke(null);

        // When - Build with just email
        Class<?> builderClass = builder.getClass();
        builderClass.getMethod("email", String.class).invoke(builder, "minimal@example.com");
        Object userInfo = builderClass.getMethod("build").invoke(builder);

        // Then
        assertThat(userInfoClass.getMethod("getEmail").invoke(userInfo)).isEqualTo("minimal@example.com");
        assertThat(userInfoClass.getMethod("getFirstName").invoke(userInfo)).isNull();
        assertThat(userInfoClass.getMethod("getLastName").invoke(userInfo)).isNull();
        assertThat(userInfoClass.getMethod("isEmailVerified").invoke(userInfo)).isEqualTo(false);
    }

    @Test
    void shouldBuildWithAllFields() throws Exception {
        // Given
        Class<?> userInfoClass = getGoogleUserInfoClass();
        Method builderMethod = userInfoClass.getMethod("builder");
        Object builder = builderMethod.invoke(null);

        // When - Build with all fields
        Class<?> builderClass = builder.getClass();
        builderClass.getMethod("email", String.class).invoke(builder, "full@example.com");
        builderClass.getMethod("firstName", String.class).invoke(builder, "Full");
        builderClass.getMethod("lastName", String.class).invoke(builder, "Name");
        builderClass.getMethod("picture", String.class).invoke(builder, "https://pic.jpg");
        builderClass.getMethod("googleId", String.class).invoke(builder, "id123");
        builderClass.getMethod("emailVerified", boolean.class).invoke(builder, true);

        Object userInfo = builderClass.getMethod("build").invoke(builder);

        // Then
        assertThat(userInfoClass.getMethod("getEmail").invoke(userInfo)).isEqualTo("full@example.com");
        assertThat(userInfoClass.getMethod("getFirstName").invoke(userInfo)).isEqualTo("Full");
        assertThat(userInfoClass.getMethod("getLastName").invoke(userInfo)).isEqualTo("Name");
        assertThat(userInfoClass.getMethod("getPicture").invoke(userInfo)).isEqualTo("https://pic.jpg");
        assertThat(userInfoClass.getMethod("getGoogleId").invoke(userInfo)).isEqualTo("id123");
        assertThat(userInfoClass.getMethod("isEmailVerified").invoke(userInfo)).isEqualTo(true);
    }
}
