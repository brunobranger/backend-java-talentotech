package com.talentotech.backend_java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import com.talentotech.backend_java.dto.CreateProductRequest;
import com.talentotech.backend_java.model.Product;
import com.talentotech.backend_java.service.ProductService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticatedFlowIntegrationTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductService productService;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void authenticatedCartCheckoutPaymentAndShipmentFlow() throws Exception {
        Product product = productService.createProduct(new CreateProductRequest(
                "Camisa auth", "x", new BigDecimal("100.00"), 10, null));

        HttpResponse<String> cartResponse = send(json("/api/carts")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build());
        String guestToken = read(cartResponse, "token").asText();

        HttpResponse<String> addResponse = send(json("/api/carts/current/items")
                .header("X-Cart-Token", guestToken)
                .POST(body("""
                        {"productId":%d,"quantity":2}
                        """.formatted(product.getId())))
                .build());
        assertEquals(200, addResponse.statusCode());

        String email = "flow-" + UUID.randomUUID() + "@test.com";
        HttpResponse<String> registerResponse = send(json("/api/auth/register")
                .header("X-Cart-Token", guestToken)
                .POST(body("""
                        {"email":"%s","password":"password-123"}
                        """.formatted(email)))
                .build());
        assertEquals(201, registerResponse.statusCode());
        String token = read(registerResponse, "token").asText();

        HttpResponse<String> mergedGuestCart = send(json("/api/carts/current")
                .header("X-Cart-Token", guestToken)
                .GET()
                .build());
        assertEquals("MERGED", read(mergedGuestCart, "status").asText());

        HttpResponse<String> currentCart = send(json("/api/carts/current")
                .header("Authorization", "Bearer " + token)
                .GET()
                .build());
        assertEquals(200, currentCart.statusCode());
        assertEquals(0, new BigDecimal("200.00")
                .compareTo(read(currentCart, "subtotal").decimalValue()));

        HttpResponse<String> checkoutResponse = send(json("/api/orders")
                .header("Authorization", "Bearer " + token)
                .POST(body("""
                        {"email":"%s","notes":"auth","shippingAddress":{
                          "recipientName":"Ana","street":"Calle 1","city":"CABA",
                          "postalCode":"1000","country":"AR"
                        }}
                        """.formatted(email)))
                .build());
        assertEquals(201, checkoutResponse.statusCode());
        String orderId = read(checkoutResponse, "publicId").asText();
        assertEquals("PENDING", read(checkoutResponse, "status").asText());
        assertEquals("Ana", read(checkoutResponse, "shippingAddress").get("recipientName").asText());

        HttpResponse<String> listResponse = send(json("/api/orders")
                .header("Authorization", "Bearer " + token)
                .GET()
                .build());
        assertEquals(200, listResponse.statusCode());
        assertTrue(read(listResponse, "totalElements").asLong() >= 1);

        HttpResponse<String> confirmResponse = send(json("/api/orders/" + orderId + "/confirm")
                .header("Authorization", "Bearer " + token)
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, confirmResponse.statusCode());
        assertEquals("CONFIRMED", read(confirmResponse, "status").asText());

        HttpResponse<String> paymentResponse = send(json("/api/orders/" + orderId + "/payments")
                .header("Authorization", "Bearer " + token)
                .POST(body("""
                        {"provider":"CARD"}
                        """))
                .build());
        assertEquals(201, paymentResponse.statusCode());
        String paymentId = read(paymentResponse, "publicId").asText();
        assertEquals("PENDING", read(paymentResponse, "status").asText());
        assertEquals(0, new BigDecimal("200.00")
                .compareTo(read(paymentResponse, "amount").decimalValue()));

        HttpResponse<String> captureResponse = send(json("/api/payments/" + paymentId + "/capture")
                .header("Authorization", "Bearer " + token)
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, captureResponse.statusCode());
        assertEquals("CAPTURED", read(captureResponse, "status").asText());

        HttpResponse<String> refundResponse = send(json("/api/payments/" + paymentId + "/refund")
                .header("Authorization", "Bearer " + token)
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, refundResponse.statusCode());
        assertEquals("REFUNDED", read(refundResponse, "status").asText());

        HttpResponse<String> shipmentResponse = send(json("/api/orders/" + orderId + "/shipments")
                .header("Authorization", "Bearer " + token)
                .POST(body("""
                        {"carrier":"Andreani"}
                        """))
                .build());
        assertEquals(201, shipmentResponse.statusCode());
        String shipmentId = read(shipmentResponse, "publicId").asText();
        assertEquals("PENDING", read(shipmentResponse, "status").asText());
        assertEquals("Ana", read(shipmentResponse, "address").get("recipientName").asText());

        HttpResponse<String> shipResponse = send(json("/api/shipments/" + shipmentId
                + "/ship?trackingNumber=TRK123")
                .header("Authorization", "Bearer " + token)
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, shipResponse.statusCode());
        assertEquals("SHIPPED", read(shipResponse, "status").asText());

        HttpResponse<String> orderAfterShip = send(json("/api/orders/" + orderId).GET().build());
        assertEquals("SHIPPED", read(orderAfterShip, "status").asText());

        HttpResponse<String> deliverResponse = send(json("/api/shipments/" + shipmentId + "/deliver")
                .header("Authorization", "Bearer " + token)
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(200, deliverResponse.statusCode());
        assertEquals("DELIVERED", read(deliverResponse, "status").asText());

        HttpResponse<String> orderAfterDeliver = send(json("/api/orders/" + orderId).GET().build());
        assertEquals("DELIVERED", read(orderAfterDeliver, "status").asText());
    }

    @Test
    void anotherUserCannotManageOrder() throws Exception {
        Product product = productService.createProduct(new CreateProductRequest(
                "Camisa owner", "x", new BigDecimal("100.00"), 10, null));

        String ownerEmail = "owner-" + UUID.randomUUID() + "@test.com";
        String ownerToken = register(ownerEmail);
        addToCurrentCart(ownerToken, product.getId());

        HttpResponse<String> checkoutResponse = send(json("/api/orders")
                .header("Authorization", "Bearer " + ownerToken)
                .POST(body("""
                        {"email":"%s"}
                        """.formatted(ownerEmail)))
                .build());
        assertEquals(201, checkoutResponse.statusCode());
        String orderId = read(checkoutResponse, "publicId").asText();

        String otherToken = register("other-" + UUID.randomUUID() + "@test.com");

        HttpResponse<String> response = send(json("/api/orders/" + orderId + "/confirm")
                .header("Authorization", "Bearer " + otherToken)
                .method("PATCH", HttpRequest.BodyPublishers.noBody())
                .build());
        assertEquals(403, response.statusCode());
    }

    @Test
    void ordersListRequiresAuthentication() throws Exception {
        HttpResponse<String> response = send(json("/api/orders").GET().build());
        assertEquals(401, response.statusCode());
    }

    private String register(String email) throws Exception {
        HttpResponse<String> response = send(json("/api/auth/register")
                .POST(body("""
                        {"email":"%s","password":"password-123"}
                        """.formatted(email)))
                .build());
        assertEquals(201, response.statusCode());
        return read(response, "token").asText();
    }

    private void addToCurrentCart(String token, Long productId) throws Exception {
        HttpResponse<String> response = send(json("/api/carts/current/items")
                .header("Authorization", "Bearer " + token)
                .POST(body("""
                        {"productId":%d,"quantity":1}
                        """.formatted(productId)))
                .build());
        assertEquals(200, response.statusCode());
    }

    private HttpRequest.Builder json(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
    }

    private HttpRequest.BodyPublisher body(String json) {
        return HttpRequest.BodyPublishers.ofString(json);
    }

    private JsonNode read(HttpResponse<String> response, String field) throws Exception {
        return objectMapper.readTree(response.body()).get(field);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
