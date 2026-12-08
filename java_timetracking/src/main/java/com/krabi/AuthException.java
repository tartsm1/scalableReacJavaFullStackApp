package com.krabi;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Authentication/authorization failure carrying the JSON error response,
 * e.g. {"error": "...", "message": "..."}.
 */
public class AuthException extends WebApplicationException {

    public AuthException(int status, String error, String message) {
        super(message, Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(body(error, message))
                .build());
    }

    private static Map<String, Object> body(String error, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", error);
        if (message != null) {
            body.put("message", message);
        }
        return body;
    }
}
