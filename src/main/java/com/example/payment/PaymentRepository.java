package com.example.payment;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class PaymentRepository {

    private final Map<String, Payment> payments = new ConcurrentHashMap<>();
    private final Map<String, Customer> customers = new ConcurrentHashMap<>();

    public PaymentRepository() {
        // Seed some customers
        customers.put("C001", new Customer("C001", "Alice Johnson", "alice@example.com", true));
        customers.put("C002", new Customer("C002", "Bob Smith", "bob@example.com", true));
        customers.put("C003", new Customer("C003", "Charlie Brown", "charlie@example.com", false));
        customers.put("C004", new Customer("C004", "Diana Prince", null, true));

        // Seed some payments
        save(new Payment("PAY-001", "C001", new BigDecimal("49.99"), "USD", "Monthly subscription"));
        save(new Payment("PAY-002", "C001", new BigDecimal("120.00"), "USD", "Premium upgrade"));
        save(new Payment("PAY-003", "C002", new BigDecimal("9.99"), "USD", "One-time purchase"));
    }

    public Payment save(Payment payment) {
        payments.put(payment.getId(), payment);
        return payment;
    }

    public Optional<Payment> findById(String id) {
        return Optional.ofNullable(payments.get(id));
    }

    public List<Payment> findAll() {
        return new ArrayList<>(payments.values());
    }

    public List<Payment> findByCustomerId(String customerId) {
        return payments.values().stream()
                .filter(p -> customerId.equals(p.getCustomerId()))
                .collect(Collectors.toList());
    }

    public Optional<Customer> findCustomerById(String id) {
        return Optional.ofNullable(customers.get(id));
    }

    public List<Customer> findAllCustomers() {
        return new ArrayList<>(customers.values());
    }
}
