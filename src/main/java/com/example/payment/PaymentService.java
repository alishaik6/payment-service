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
        // Guard against null email values and use a reliable masking strategy based on the '@' separator.
        for (Customer customer : customers) {
            String email = customer.getEmail();
            if (email != null) {
                int atIdx = email.indexOf('@');
                // If we find a domain part, keep the first character and the domain; otherwise mask whole email.
                if (atIdx > 1) {
                    String masked = email.substring(0, 1) + "***" + email.substring(atIdx);
                    customer.setEmail(masked);
                } else {
                    // Fallback masking when email format is unexpected.
                    customer.setEmail("***");
                }
            }
            // If email is null we simply leave it as null – no masking needed.
        }
        return customers;
    }

    public Payment processPayment(String customerId, BigDecimal amount, String currency, String description) {
        // Validate input – customerId must not be null.
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID must not be null");
        }
        // -------- BUG: no null-check on customerId --------
        // When customerId is null, calling .length() here throws:
        //   NullPointerException: Cannot invoke String.length() because customerId is null
        // This simulates a missing validation that a real service might have.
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
