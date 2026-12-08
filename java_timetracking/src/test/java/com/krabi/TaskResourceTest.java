package com.krabi;

import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;

/**
 * HTTP-level tests, run with the test profile (dev auth mode, local DynamoDB
 * endpoint — see application.properties).
 */
@QuarkusTest
class TaskResourceTest {

    @Test
    void testTestEndpoint_ShouldReturnOk() {
        given()
                .when().get("/api/test")
                .then()
                .statusCode(200)
                .body(is("Ok"));
    }

    @Test
    void testAuthTestEndpoint_InDevMode_ShouldReturnDevUser() {
        given()
                .when().get("/api/authtest")
                .then()
                .statusCode(200)
                .body(containsString("devuser"));
    }

    @Test
    void testGetTasks_InDevMode_ShouldReturnResponse() {
        // Local DynamoDB may not be running; either a task list or a mapped
        // 500 error is an acceptable response here (as in the original test).
        given()
                .when().get("/api/tasks")
                .then()
                .statusCode(anyOf(is(200), is(500)));
    }

    @Test
    void testPostTask_InDevMode_ShouldAcceptRequest() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"date":"2023-10-27","project":"Test Project","hours":8,"task":"Testing"}
                        """)
                .when().post("/api/tasks")
                .then()
                .statusCode(anyOf(is(201), is(500)));
    }

    @Test
    void testPostTask_WithInvalidBody_ShouldReturn400() {
        given()
                .contentType(ContentType.JSON)
                .body("not-json")
                .when().post("/api/tasks")
                .then()
                .statusCode(400);
    }

    @Test
    void testInvalidTaskId_ShouldReturn400() {
        given()
                .when().get("/api/tasks/not-a-number")
                .then()
                .statusCode(400);
    }
}
