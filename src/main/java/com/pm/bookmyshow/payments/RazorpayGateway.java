package com.pm.bookmyshow.payments;

import com.pm.bookmyshow.Exceptions.PaymentGatewayAuthException;
import com.pm.bookmyshow.Exceptions.PaymentGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Component
public class RazorpayGateway {

    private final RestClient http;
    private final String keyId;
    private final String keySecret;

    public RazorpayGateway(
            @Value("${razorpay.key-id:}") String keyId,
            @Value("${razorpay.key-secret:}") String keySecret) {
        this.keyId = keyId;
        this.keySecret = keySecret;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);

        this.http = RestClient.builder()
                .baseUrl("https://api.razorpay.com/v1")
                .requestFactory(factory)
                .build();
    }

    public boolean isEnabled() {
        return !keyId.isBlank() && !keySecret.isBlank();
    }

    public String getKeyId() {
        return keyId;
    }

    public RazorpayOrder createOrder(
            String receipt, long amountPaise, String currency) {
        return createOrder(receipt, amountPaise, currency, List.of());
    }

    public RazorpayOrder createOrder(
            String receipt, long amountPaise, String currency, List<Long> registrationIds) {

        Map<String, Object> body = registrationIds.isEmpty()
                ? Map.of(
                        "amount", amountPaise,
                        "currency", currency,
                        "receipt", receipt,
                        "payment_capture", 1)
                : Map.of(
                        "amount", amountPaise,
                        "currency", currency,
                        "receipt", receipt,
                        "payment_capture", 1,
                        "notes", Map.of("registrationIds", registrationIds.toString()));

        try {
            JsonNode order = http.post()
                    .uri("/orders")
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            String orderId = order == null ? "" : order.path("id").asText("");
            if (orderId.isBlank()) {
                throw new PaymentGatewayException("Razorpay did not return an order id");
            }

            return new RazorpayOrder(
                    orderId,
                    order.path("amount").asLong(amountPaise),
                    order.path("currency").asText(currency));
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401 || status == 403) {
                throw new PaymentGatewayAuthException("Razorpay rejected the API credentials");
            }
            throw new PaymentGatewayException("Razorpay order creation failed");
        } catch (RestClientException ex) {
            throw new PaymentGatewayException("Unable to reach Razorpay");
        }
    }

    public RazorpayOrder fetchOrder(String orderId) {
        try {
            JsonNode order = http.get()
                    .uri("/orders/{id}", orderId)
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth())
                    .retrieve()
                    .body(JsonNode.class);

            if (order == null || order.path("id").asText("").isBlank()) {
                throw new PaymentGatewayException("Razorpay did not return an order");
            }

            return new RazorpayOrder(
                    order.path("id").asText(""),
                    order.path("amount").asLong(0),
                    order.path("currency").asText(""));
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401 || status == 403) {
                throw new PaymentGatewayAuthException("Razorpay rejected the API credentials");
            }
            throw new PaymentGatewayException("Unable to fetch the Razorpay order");
        } catch (RestClientException ex) {
            throw new PaymentGatewayException("Unable to reach Razorpay");
        }
    }

    public RazorpayPayment fetchPayment(String paymentId) {
        try {
            JsonNode payment = http.get()
                    .uri("/payments/{id}", paymentId)
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth())
                    .retrieve()
                    .body(JsonNode.class);

            if (payment == null || payment.path("id").asText("").isBlank()) {
                throw new PaymentGatewayException("Razorpay did not return a payment");
            }

            return new RazorpayPayment(
                    payment.path("id").asText(""),
                    payment.path("order_id").asText(""),
                    payment.path("amount").asLong(0),
                    payment.path("currency").asText(""),
                    payment.path("status").asText(""),
                    payment.path("captured").asBoolean(false));
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401 || status == 403) {
                throw new PaymentGatewayAuthException("Razorpay rejected the API credentials");
            }
            throw new PaymentGatewayException("Unable to fetch the Razorpay payment");
        } catch (RestClientException ex) {
            throw new PaymentGatewayException("Unable to reach Razorpay");
        }
    }

    public boolean verifySignature(String orderId, String paymentId, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(
                    (orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(digest, HexFormat.of().parseHex(signature));
        } catch (Exception ex) {
            return false;
        }
    }

    private String basicAuth() {
        return Base64.getEncoder().encodeToString(
                (keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
    }

    public record RazorpayOrder(String id, long amount, String currency) {
    }

    public record RazorpayPayment(
            String id,
            String orderId,
            long amount,
            String currency,
            String status,
            boolean captured) {
    }
}
