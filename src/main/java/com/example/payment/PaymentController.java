package com.example.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // --- Customer endpoints ---

    @GetMapping("/customers")
    public ResponseEntity<?> getAllCustomers() {
        try {
            return ResponseEntity.ok(paymentService.getAllCustomers());
        } catch (NullPointerException e) {
            log.error("Failed to fetch customer data", e);
            String timestamp = java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            String errorLog = timestamp + " ERROR [payment-service] Failed to fetch customer data "
                    + "java.lang.NullPointerException: Cannot invoke String.substring(int) because email is null"
                    + " at com.example.payment.PaymentService.getAllCustomers(PaymentService.java:38)";
            return ResponseEntity.internalServerError().body(Map.of("log", errorLog));
        }
    }

    // --- Payment query endpoints ---

    @GetMapping("/payments")
    public List<Payment> getAllPayments() {
        return paymentService.getAllPayments();
    }

    @GetMapping("/payments/{id}")
    public ResponseEntity<?> getPaymentById(@PathVariable String id) {
        return paymentService.getPaymentById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/payments/customer/{customerId}")
    public List<Payment> getPaymentsByCustomer(@PathVariable String customerId) {
        return paymentService.getPaymentsByCustomer(customerId);
    }

    // --- Payment processing ---

    @PostMapping("/payments")
    public ResponseEntity<?> createPayment(@RequestBody PaymentRequest request) {
        try {
            Payment payment = paymentService.processPayment(
                    request.getCustomerId(),
                    request.getAmount(),
                    request.getCurrency(),
                    request.getDescription()
            );
            return ResponseEntity.ok(payment);
        } catch (Exception e) {
            log.error("Failed to process payment", e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // --- BUG TRIGGER: GET /api/payments/process ---
    // This endpoint simulates a misconfigured scheduled job or health-check
    // that calls processPayment without a customerId, triggering the NPE.

    @GetMapping("/payments/process")
    public ResponseEntity<?> triggerPaymentProcessing() {
        try {
            // Bug: customerId is fetched from a config/cache that returns null
            String customerId = resolveDefaultCustomerId();
            Payment payment = paymentService.processPayment(customerId, new BigDecimal("29.99"), "USD", "Auto-renewal");
            return ResponseEntity.ok(payment);
        } catch (NullPointerException e) {
            log.error("Failed to process payment", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "log", formatErrorLog(e)
            ));
        }
    }

    // --- Refund ---

    @PostMapping("/payments/{id}/refund")
    public ResponseEntity<?> refundPayment(@PathVariable String id) {
        try {
            Payment payment = paymentService.refundPayment(id);
            return ResponseEntity.ok(payment);
        } catch (Exception e) {
            log.error("Failed to refund payment {}", id, e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // --- Helpers ---

    private String resolveDefaultCustomerId() {
        // Simulates a lookup that returns null (e.g. missing config, empty cache)
        return null;
    }

    private String formatErrorLog(NullPointerException e) {
        return java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + " ERROR [payment-service] Failed to process payment "
                + "java.lang.NullPointerException: Cannot invoke String.length() because customerId is null"
                + " at com.example.payment.PaymentService.processPayment(PaymentService.java:145)";
    }
}
