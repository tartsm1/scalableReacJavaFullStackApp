package com.krabi;

import java.util.List;
import java.util.Map;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@RunOnVirtualThread
public class TaskResource {

    private final TaskService taskService;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;

    @Inject
    public TaskResource(TaskService taskService, CurrentUser currentUser, ObjectMapper objectMapper) {
        this.taskService = taskService;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
    }

    @GET
    @Path("/test")
    @Produces(MediaType.TEXT_PLAIN)
    public String test() {
        return "Ok";
    }

    @GET
    @Path("/authtest")
    @Secured
    @Produces(MediaType.TEXT_PLAIN)
    public String authTest() {
        return "User authenticated - " + currentUser.username();
    }

    @GET
    @Path("/tasks")
    @Secured
    public List<Task> listTasks() {
        return taskService.listTasks(currentUser.username());
    }

    @GET
    @Path("/tasks/{id}")
    @Secured
    public Task getTask(@PathParam("id") String idParam) {
        long id = parseId(idParam);
        return authorizedTask(id);
    }

    @POST
    @Path("/tasks")
    @Secured
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createTask(String body) {
        Task task = parseBody(body);
        Task created = taskService.createTask(task.withUsername(currentUser.username()));
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/tasks/{id}")
    @Secured
    @Consumes(MediaType.APPLICATION_JSON)
    public Response updateTask(@PathParam("id") String idParam, String body) {
        long id = parseId(idParam);
        Task task = parseBody(body);
        authorizedTask(id);
        taskService.updateTask(task.withIdAndUsername(id, currentUser.username()));
        return Response.noContent().build();
    }

    @DELETE
    @Path("/tasks/{id}")
    @Secured
    public Response deleteTask(@PathParam("id") String idParam) {
        long id = parseId(idParam);
        authorizedTask(id);
        taskService.deleteTask(id);
        return Response.noContent().build();
    }

    private long parseId(String idParam) {
        try {
            return Long.parseLong(idParam);
        } catch (NumberFormatException e) {
            throw badRequest("Invalid task ID");
        }
    }

    private Task parseBody(String body) {
        try {
            // Jackson 3 rejects missing primitives (id, hours) by default;
            // keep the Jackson 2 behaviour of defaulting them to 0.
            return objectMapper.readerFor(Task.class)
                    .without(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                    .readValue(body);
        } catch (Exception e) {
            throw badRequest("Invalid request body");
        }
    }

    private WebApplicationException badRequest(String message) {
        return new WebApplicationException(Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", message))
                .build());
    }

    /**
     * Fetches a task by ID, verifies it exists (404) and that the requesting
     * user owns it (403). Returns the verified task.
     */
    private Task authorizedTask(long id) {
        Task task = taskService.getTask(id);
        if (task == null) {
            throw new WebApplicationException(Response.status(Response.Status.NOT_FOUND).build());
        }
        String username = currentUser.username();
        if (username != null && !username.equals(task.username())) {
            throw new WebApplicationException(Response.status(Response.Status.FORBIDDEN)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(Map.of("error", "Access denied"))
                    .build());
        }
        return task;
    }
}
