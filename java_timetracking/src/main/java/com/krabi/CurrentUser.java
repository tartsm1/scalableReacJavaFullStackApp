package com.krabi;

import jakarta.enterprise.context.RequestScoped;

/**
 * Holds the authenticated user for the current request, set by
 * {@link AuthenticationFilter}.
 */
@RequestScoped
public class CurrentUser {

    private UserInfo userInfo;

    public UserInfo get() {
        return userInfo;
    }

    public void set(UserInfo userInfo) {
        this.userInfo = userInfo;
    }

    public String username() {
        return userInfo != null ? userInfo.username() : null;
    }
}
