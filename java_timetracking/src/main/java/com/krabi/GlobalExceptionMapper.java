package com.krabi;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Global error handler: unexpected failures become
 * 500 {"error": message}, like the old router failure handler.
 */
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionMapper.class);

    @Context
    UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable failure) {
        if (failure instanceof WebApplicationException wae) {
            return wae.getResponse();
        }
        String message = failure.getMessage() != null ? failure.getMessage() : "Internal server error";
        logger.error("Request failed: {}, status: 500", uriInfo != null ? uriInfo.getPath() : "?", failure);
        return Response.serverError()
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", message))
                .build();
    }
}
