package com.krabi;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.ws.rs.NameBinding;

/**
 * Marks a resource method (or class) as requiring authentication via
 * {@link AuthenticationFilter}. Optionally requires Cognito group membership.
 */
@NameBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.TYPE, ElementType.METHOD })
public @interface Secured {

    /** Cognito groups the user must belong to (all of them). Empty = any authenticated user. */
    String[] roles() default {};
}
