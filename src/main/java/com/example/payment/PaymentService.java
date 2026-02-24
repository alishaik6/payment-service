package com.example.payment;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    public Optional<Payment> getPaymentById(String paymentId) {
        return paymentRepository.findById(paymentId);
    }

    public List<Payment> getPaymentsByCustomer(String customerId) {
        return paymentRepository.findByCustomerId(customerId);
    }

    public List<Customer> getAllCustomers() {
        List<Customer> customers = paymentRepository.findAllCustomers();
        // Mask customer emails before returning (e.g. "alice@example.com" -> "a***@example.com")
        // Defensive handling: some customers may have a null email or an unexpected format.
        for (Customer customer : customers) {
            String email = customer.getEmail();
            if (email != null && email.contains("@")) {
                int atIdx = email.indexOf('@');
                // Keep the first character, replace the rest of the local‑part with ***
                String masked = email.substring(0, 1) + "***" + email.substring(atIdx);
                customer.setEmail(masked);
            } else {
                // Leave email as‑is (null or malformed) to avoid NPEs or incorrect masking
                customer.setEmail(email);
            }
        }
        return customers;
    }

    public Payment processPayment(String customerId, BigDecimal amount, String currency, String description) {
        // Validate customerId – it must be non‑null and within acceptable length.
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID must not be null");
        }
        if (customerId.length() > 20) {
            throw new IllegalArgumentException("Customer ID too long");
        }

        Customer customer = paymentRepository.findCustomerById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        if (!customer.isActive()) {
            throw new IllegalStateException("Customer account is inactive: " + customerId);
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }

        if (amount.compareTo(new BigDecimal("10000")) > 0) {
            throw new IllegalArgumentException("Payment amount exceeds maximum limit of 10,000");
        }

        String paymentId = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Payment payment = new Payment(paymentId, customerId, amount, currency != null ? currency : "USD", description);
        payment.setStatus(Payment.PaymentStatus.COMPLETED);

        return paymentRepository.save(payment);
    }

    public Payment refundPayment(String paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded. Current status: " + payment.getStatus());
        }

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        return paymentRepository.save(payment);
    }
}
