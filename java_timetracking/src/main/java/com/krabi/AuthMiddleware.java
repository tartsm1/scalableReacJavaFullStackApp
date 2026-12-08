package com.krabi;

import java.util.List;
import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class AuthMiddleware {

    private static final Logger logger = LoggerFactory.getLogger(AuthMiddleware.class);
    private static final String DEVUSER = "devuser";
    static final String USERNAME = "username";
    protected static final String INVALID_TOKEN = "Invalid token";
    protected static final String MISSING_OR_INVALID_AUTHORIZATION_HEADER = "Missing or invalid Authorization header";
    protected static final String AUTHENTICATION_REQUIRED = "Authentication required";
    protected static final String INSUFFICIENT_PERMISSIONS = "Insufficient permissions";
    static final String PLEASE_SET_AWS_ENVIRONMENT_VARIABLES = "Please set COGNITO_USER_POOL_ID, COGNITO_CLIENT_ID, and AWS_REGION environment variables.";

    private final CognitoAuthService authService;

    @Inject
    public AuthMiddleware(
            @ConfigProperty(name = "dev", defaultValue = "false") boolean isDev,
            @ConfigProperty(name = "COGNITO_USER_POOL_ID") Optional<String> userPoolId,
            @ConfigProperty(name = "COGNITO_CLIENT_ID") Optional<String> clientId,
            @ConfigProperty(name = "AWS_REGION") Optional<String> region) {
        logger.info("isDev: {}", isDev);
        if (isDev) {
            this.authService = null;
            return;
        }
        if (userPoolId.isEmpty() || clientId.isEmpty() || region.isEmpty()) {
            logger.warn(PLEASE_SET_AWS_ENVIRONMENT_VARIABLES);
            throw new IllegalStateException(PLEASE_SET_AWS_ENVIRONMENT_VARIABLES);
        }
        logger.debug("userPoolId: {}", userPoolId.get());
        logger.debug("clientId: {}", clientId.get());
        logger.debug("region: {}", region.get());
        this.authService = new CognitoAuthService(userPoolId.get(), clientId.get(), region.get());
    }

    public AuthMiddleware(CognitoAuthService authService) {
        this.authService = authService;
    }

    public AuthMiddleware() {
        // In development environment
        this.authService = null;
    }

    void onStart(@Observes StartupEvent event) {
        // Forces eager initialization so that missing Cognito configuration
        // fails at application startup.
    }

    /**
     * Validates the Authorization header and returns the authenticated user.
     * In development mode returns a fixed dev user without validation.
     *
     * @throws AuthException with status 401 when authentication fails
     */
    public UserInfo authenticate(String authHeader) {
        if (authService == null) { // In development environment
            logger.info("In development - devuser");
            return new UserInfo(null, null, DEVUSER, List.of());
        }

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AuthException(401, MISSING_OR_INVALID_AUTHORIZATION_HEADER, null);
        }

        String token = authHeader.substring(7); // Remove "Bearer " prefix
        try {
            return authService.validateToken(token);
        } catch (AuthException e) {
            throw e;
        } catch (Exception e) {
            throw new AuthException(401, INVALID_TOKEN, e.getMessage());
        }
    }

    /**
     * @throws AuthException with status 401 when there is no user, 403 when the
     *                       user does not belong to the required group
     */
    public void requireRole(UserInfo user, String role) {
        if (user == null) {
            throw new AuthException(401, AUTHENTICATION_REQUIRED, null);
        }
        if (user.groups() == null || !user.groups().contains(role)) {
            throw new AuthException(403, INSUFFICIENT_PERMISSIONS, "required role: " + role);
        }
    }

    boolean isDev() {
        return authService == null;
    }
}
