package com.krabi;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.auth0.jwt.exceptions.JWTVerificationException;

@ExtendWith(MockitoExtension.class)
class AuthMiddlewareTest {

    @Mock
    private CognitoAuthService authService;

    private AuthMiddleware authMiddleware;

    @BeforeEach
    public void setUp() {
        authMiddleware = new AuthMiddleware(authService);
    }

    @Test
    void authenticate_ShouldSucceed_WhenTokenIsValid() {
        UserInfo userInfo = new UserInfo("sub", "test@example.com", "testuser", List.of());
        when(authService.validateToken("valid-token")).thenReturn(userInfo);

        UserInfo result = authMiddleware.authenticate("Bearer valid-token");

        assertEquals(userInfo, result);
    }

    @Test
    void authenticate_ShouldFail_WhenNoAuthHeader() {
        AuthException ex = assertThrows(AuthException.class, () -> authMiddleware.authenticate(null));

        assertEquals(401, ex.getResponse().getStatus());
    }

    @Test
    void authenticate_ShouldFail_WhenInvalidAuthHeaderFormat() {
        AuthException ex = assertThrows(AuthException.class, () -> authMiddleware.authenticate("InvalidFormat"));

        assertEquals(401, ex.getResponse().getStatus());
    }

    @Test
    void authenticate_ShouldFail_WhenTokenIsInvalid() {
        when(authService.validateToken("invalid-token")).thenThrow(new JWTVerificationException("Invalid token"));

        AuthException ex = assertThrows(AuthException.class,
                () -> authMiddleware.authenticate("Bearer invalid-token"));

        assertEquals(401, ex.getResponse().getStatus());
    }

    @Test
    void authenticate_ShouldSetDevUser_WhenInDevMode() {
        AuthMiddleware devMiddleware = new AuthMiddleware(); // No authService

        UserInfo result = devMiddleware.authenticate(null);

        assertEquals("devuser", result.username());
    }

    @Test
    void requireRole_ShouldSucceed_WhenUserHasRole() {
        UserInfo user = new UserInfo(null, null, "testuser", List.of("admin"));

        assertDoesNotThrow(() -> authMiddleware.requireRole(user, "admin"));
    }

    @Test
    void requireRole_ShouldFail_WhenUserDoesNotHaveRole() {
        UserInfo user = new UserInfo(null, null, "testuser", List.of("user"));

        AuthException ex = assertThrows(AuthException.class, () -> authMiddleware.requireRole(user, "admin"));

        assertEquals(403, ex.getResponse().getStatus());
    }

    @Test
    void requireRole_ShouldFail_WhenUserIsNotAuthenticated() {
        AuthException ex = assertThrows(AuthException.class, () -> authMiddleware.requireRole(null, "admin"));

        assertEquals(401, ex.getResponse().getStatus());
    }

    @Test
    void requireRole_ShouldFail_WhenUserHasNullGroups() {
        UserInfo user = new UserInfo(null, null, "testuser", null); // no groups

        AuthException ex = assertThrows(AuthException.class, () -> authMiddleware.requireRole(user, "admin"));

        assertEquals(403, ex.getResponse().getStatus());
    }
}
