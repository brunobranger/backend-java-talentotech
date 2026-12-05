package com.talentotech.backend_java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@test.com";
    private static final String ADMIN_PASSWORD = "admin-password";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final HttpClient client = HttpClient.newHttpClient();

    private String adminToken;

    @BeforeEach
    void setUpAdmin() throws Exception {
        if (userRepository.findByEmailIgnoreCase(ADMIN_EMAIL).isEmpty()) {
            userRepository.save(new User(ADMIN_EMAIL, passwordEncoder.encode(ADMIN_PASSWORD), Role.ADMIN));
        }
        adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    @Test
    void createProductReturns201AndLocation() throws Exception {
        HttpResponse<String> response = send(admin(json("/api/products"))
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"name":"Camisa API","description":"Algodón","price":15000.00,"stock":10}
                        """))
                .build());

        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Location").isPresent());

        JsonNode body = objectMapper.readTree(response.body());
        assertTrue(body.get("id").asLong() > 0);
        assertEquals(0, new BigDecimal("15000.00").compareTo(body.get("price").decimalValue()));
    }

    @Test
    void productWriteRequiresAuthentication() throws Exception {
        HttpResponse<String> response = send(json("/api/products")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"name":"Camisa sin auth","description":"x","price":100.00,"stock":1}
                        """))
                .build());

        assertEquals(401, response.statusCode());
    }

    @Test
    void invalidProductReturnsProblemDetailWithFieldErrors() throws Exception {
        HttpResponse<String> response = send(admin(json("/api/products"))
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"name":"","description":"x","price":0,"stock":-1}
                        """))
                .build());

        assertEquals(400, response.statusCode());
        JsonNode body = objectMapper.readTree(response.body());
        assertEquals(400, body.get("status").asInt());
        assertTrue(body.get("errors").has("name"));
        assertTrue(body.get("errors").has("price"));
        assertTrue(body.get("errors").has("stock"));
    }

    @Test
    void productListIsPaged() throws Exception {
        HttpResponse<String> response = send(json("/api/products?page=0&size=5").GET().build());

        assertEquals(200, response.statusCode());
        JsonNode body = objectMapper.readTree(response.body());
        assertTrue(body.has("content"));
        assertTrue(body.has("totalElements"));
        assertEquals(0, body.get("page").asInt());
        assertEquals(5, body.get("size").asInt());
    }

    @Test
    void invalidPriceRangeReturns400() throws Exception {
        HttpResponse<String> response = send(
                json("/api/products?minPrice=500&maxPrice=100").GET().build());

        assertEquals(400, response.statusCode());
    }

    @Test
    void registerLoginAndMe() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@test.com";
        String password = "password-123";

        HttpResponse<String> registerResponse = send(json("/api/auth/register")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)))
                .build());
        assertEquals(201, registerResponse.statusCode());
        String token = objectMapper.readTree(registerResponse.body()).get("token").asText();
        assertNotNull(token);

        HttpResponse<String> meResponse = send(json("/api/auth/me")
                .header("Authorization", "Bearer " + token)
                .GET()
                .build());
        assertEquals(200, meResponse.statusCode());
        assertEquals(email, objectMapper.readTree(meResponse.body()).get("email").asText());

        HttpResponse<String> loginResponse = send(json("/api/auth/login")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)))
                .build());
        assertEquals(200, loginResponse.statusCode());
        assertNotNull(objectMapper.readTree(loginResponse.body()).get("token").asText());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        HttpResponse<String> response = send(json("/api/auth/login")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s","password":"wrong-password"}
                        """.formatted(ADMIN_EMAIL)))
                .build());

        assertEquals(401, response.statusCode());
        assertEquals(401, objectMapper.readTree(response.body()).get("status").asInt());
    }

    @Test
    void meRequiresAuthentication() throws Exception {
        HttpResponse<String> response = send(json("/api/auth/me").GET().build());

        assertEquals(401, response.statusCode());
        assertEquals(401, objectMapper.readTree(response.body()).get("status").asInt());
    }

    @Test
    void cartCheckoutConfirmAndCancelFlow() throws Exception {
        long productId = createProduct("Camisa flujo", "100.00", 10);

        HttpResponse<String> cartResponse = send(json("/api/carts").POST(
                HttpRequest.BodyPublishers.noBody()).build());
        assertEquals(201, cartResponse.statusCode());
        String cartToken = objectMapper.readTree(cartResponse.body()).get("token").asText();
        assertNotNull(cartToken);

        HttpResponse<String> addResponse = send(json("/api/carts/current/items")
                .header("X-Cart-Token", cartToken)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"productId":%d,"quantity":2}
                        """.formatted(productId)))
                .build());
        assertEquals(200, addResponse.statusCode());
        JsonNode cart = objectMapper.readTree(addResponse.body());
        assertEquals(0, new BigDecimal("200.00").compareTo(cart.get("subtotal").decimalValue()));

        HttpResponse<String> checkoutResponse = send(json("/api/orders")
                .header("X-Cart-Token", cartToken)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"a@b.com","notes":"entregar"}
                        """))
                .build());
        assertEquals(201, checkoutResponse.statusCode());
        assertTrue(checkoutResponse.headers().firstValue("Location").isPresent());
        JsonNode order = objectMapper.readTree(checkoutResponse.body());
        String publicId = order.get("publicId").asText();
        assertEquals("PENDING", order.get("status").asText());
        assertEquals(0, new BigDecimal("200.00").compareTo(order.get("total").decimalValue()));

        assertEquals(200, send(json("/api/orders/" + publicId).GET().build()).statusCode());

        HttpResponse<String> confirmResponse = send(json("/api/orders/" + publicId + "/confirm")
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, confirmResponse.statusCode());
        assertEquals("CONFIRMED", objectMapper.readTree(confirmResponse.body()).get("status").asText());

        HttpResponse<String> cancelResponse = send(json("/api/orders/" + publicId + "/cancel")
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, cancelResponse.statusCode());
        assertEquals("CANCELLED", objectMapper.readTree(cancelResponse.body()).get("status").asText());

        HttpResponse<String> productResponse = send(json("/api/products/" + productId).GET().build());
        assertEquals(10, objectMapper.readTree(productResponse.body()).get("stock").asInt());
    }

    @Test
    void missingCartTokenReturns400() throws Exception {
        HttpResponse<String> response = send(json("/api/carts/current").GET().build());

        assertEquals(400, response.statusCode());
        assertEquals(400, objectMapper.readTree(response.body()).get("status").asInt());
    }

    @Test
    void unknownCartReturns404() throws Exception {
        HttpResponse<String> response = send(json("/api/carts/current")
                .header("X-Cart-Token", "does-not-exist")
                .GET()
                .build());

        assertEquals(404, response.statusCode());
    }

    @Test
    void openApiAndHealthArePublic() throws Exception {
        HttpResponse<String> apiDocs = send(json("/v3/api-docs").GET().build());
        assertEquals(200, apiDocs.statusCode());
        assertTrue(objectMapper.readTree(apiDocs.body()).has("openapi"));

        assertEquals(200, send(json("/actuator/health").GET().build()).statusCode());
    }

    @Test
    void customerCannotWriteProducts() throws Exception {
        String email = "customer-" + UUID.randomUUID() + "@test.com";
        String token = register(email);

        HttpResponse<String> response = send(json("/api/products")
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"name":"Camisa customer","description":"x","price":100.00,"stock":1}
                        """))
                .build());

        assertEquals(403, response.statusCode());
        assertEquals(403, objectMapper.readTree(response.body()).get("status").asInt());
    }

    @Test
    void checkoutEmptyCartReturns400() throws Exception {
        HttpResponse<String> cartResponse = send(json("/api/carts").POST(
                HttpRequest.BodyPublishers.noBody()).build());
        String cartToken = objectMapper.readTree(cartResponse.body()).get("token").asText();

        HttpResponse<String> response = send(json("/api/orders")
                .header("X-Cart-Token", cartToken)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"a@b.com"}
                        """))
                .build());

        assertEquals(400, response.statusCode());
        assertEquals("Cannot checkout an empty cart",
                objectMapper.readTree(response.body()).get("detail").asText());
    }

    private String register(String email) throws Exception {
        HttpResponse<String> response = send(json("/api/auth/register")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s","password":"password-123"}
                        """.formatted(email)))
                .build());
        assertEquals(201, response.statusCode());
        return objectMapper.readTree(response.body()).get("token").asText();
    }

    private String login(String email, String password) throws Exception {
        HttpResponse<String> response = send(json("/api/auth/login")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)))
                .build());
        assertEquals(200, response.statusCode());
        return objectMapper.readTree(response.body()).get("token").asText();
    }

    private long createProduct(String name, String price, int stock) throws Exception {
        HttpResponse<String> response = send(admin(json("/api/products"))
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"name":"%s","description":"x","price":%s,"stock":%d}
                        """.formatted(name, price, stock)))
                .build());
        assertEquals(201, response.statusCode());
        return objectMapper.readTree(response.body()).get("id").asLong();
    }

    private HttpRequest.Builder json(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
    }

    private HttpRequest.Builder admin(HttpRequest.Builder builder) {
        return builder.header("Authorization", "Bearer " + adminToken);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
