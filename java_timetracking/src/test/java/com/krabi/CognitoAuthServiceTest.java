package com.krabi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class CognitoAuthServiceTest {

    @Test
    void testConstructor_ShouldInitializeSuccessfully() {
        // Constructor initializes JwkProvider with a URL that may or may not be reachable,
        // but the URL itself is valid, so construction should succeed.
        CognitoAuthService service = new CognitoAuthService("us-east-1_TestPool", "testClientId", "us-east-1");
        assertNotNull(service);
        service.close();
    }

    @Test
    void testClose_ShouldNotThrow() {
        CognitoAuthService service = new CognitoAuthService("us-east-1_TestPool", "testClientId", "us-east-1");
        assertDoesNotThrow(service::close);
    }

    @Test
    void testClose_MultipleTimes_ShouldNotThrow() {
        CognitoAuthService service = new CognitoAuthService("us-east-1_TestPool", "testClientId", "us-east-1");
        assertDoesNotThrow(() -> {
            service.close();
            service.close(); // Should handle double-close gracefully
        });
    }

    @Test
    void testValidateToken_ShouldFailWithGarbageToken() {
        CognitoAuthService service = new CognitoAuthService("us-east-1_TestPool", "testClientId", "us-east-1");

        Exception ex = assertThrows(Exception.class, () -> service.validateToken("not-a-valid-jwt-token"));
        assertNotNull(ex.getMessage());
    }
}
