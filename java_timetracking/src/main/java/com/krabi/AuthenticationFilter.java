package com.krabi;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.ext.Provider;

/**
 * Applies to endpoints annotated with {@link Secured}: authenticates the
 * request (Cognito JWT, or a fixed dev user in development mode) and stores
 * the user in the request-scoped {@link CurrentUser}.
 */
@Provider
@Secured
@Priority(Priorities.AUTHENTICATION)
public class AuthenticationFilter implements ContainerRequestFilter {

    @Inject
    AuthMiddleware authMiddleware;

    @Inject
    CurrentUser currentUser;

    @Context
    ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        UserInfo user = authMiddleware.authenticate(requestContext.getHeaderString(HttpHeaders.AUTHORIZATION));
        for (String role : requiredRoles()) {
            authMiddleware.requireRole(user, role);
        }
        currentUser.set(user);
    }

    private String[] requiredRoles() {
        Secured secured = resourceInfo.getResourceMethod() != null
                ? resourceInfo.getResourceMethod().getAnnotation(Secured.class)
                : null;
        if (secured == null && resourceInfo.getResourceClass() != null) {
            secured = resourceInfo.getResourceClass().getAnnotation(Secured.class);
        }
        return secured != null ? secured.roles() : new String[0];
    }
}
