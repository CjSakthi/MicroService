package com.ecommerce.payment.service;

import com.ecommerce.common.dto.NotificationDto;
import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.payment.dto.PaymentRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.entity.PaymentMethod;
import com.ecommerce.payment.entity.PaymentStatus;
import com.ecommerce.payment.feign.NotificationClient;
import com.ecommerce.payment.feign.OrderClient;
import com.ecommerce.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderClient orderClient;
    private final NotificationClient notificationClient;

    public PaymentResponse initiatePayment(PaymentRequest request) {
        // Check for duplicate payment
        paymentRepository.findByOrderId(request.getOrderId()).ifPresent(p -> {
            if (p.getStatus() == PaymentStatus.COMPLETED) {
                throw new BadRequestException("Payment already completed for order: " + request.getOrderId());
            }
        });

        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid payment method: " + request.getPaymentMethod());
        }

        Payment payment = Payment.builder()
                .orderId(request.getOrderId())
                .userId(request.getUserId())
                .amount(request.getAmount())
                .status(PaymentStatus.PROCESSING)
                .paymentMethod(method)
                .build();

        Payment saved = paymentRepository.save(payment);

        // Simulate payment processing
        boolean paymentSuccess = processPaymentGateway(request);

        if (paymentSuccess) {
            saved.setStatus(PaymentStatus.COMPLETED);
            saved.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
            saved.setPaidAt(LocalDateTime.now());

            // Update order status to CONFIRMED
            try {
                orderClient.updateOrderStatus(request.getOrderId(), "CONFIRMED");
            } catch (Exception e) {
                log.warn("Could not update order status: {}", e.getMessage());
            }

            // Send success notification
            try {
                NotificationDto notification = NotificationDto.builder()
                        .userId(request.getUserId())
                        .subject("Payment Successful")
                        .message(String.format("Payment of $%.2f for order #%d was successful. Transaction ID: %s",
                                request.getAmount(), request.getOrderId(), saved.getTransactionId()))
                        .type("EMAIL")
                        .referenceId(String.valueOf(request.getOrderId()))
                        .referenceType("PAYMENT")
                        .build();
                notificationClient.sendNotification(notification);
            } catch (Exception e) {
                log.warn("Could not send payment notification: {}", e.getMessage());
            }

            log.info("Payment successful for order {}, txn: {}", request.getOrderId(), saved.getTransactionId());
        } else {
            saved.setStatus(PaymentStatus.FAILED);
            saved.setFailureReason("Payment gateway declined the transaction");

            // Update order status to CANCELLED
            try {
                orderClient.updateOrderStatus(request.getOrderId(), "CANCELLED");
            } catch (Exception e) {
                log.warn("Could not cancel order after payment failure: {}", e.getMessage());
            }

            log.warn("Payment failed for order {}", request.getOrderId());
        }

        Payment updated = paymentRepository.save(saved);
        return mapToResponse(updated);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", id));
        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "orderId", orderId));
        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByUserId(Long userId) {
        return paymentRepository.findByUserId(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public PaymentResponse refundPayment(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", id));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new BadRequestException("Only completed payments can be refunded");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        Payment refunded = paymentRepository.save(payment);

        // Update order status to REFUNDED
        try {
            orderClient.updateOrderStatus(payment.getOrderId(), "REFUNDED");
        } catch (Exception e) {
            log.warn("Could not update order status on refund: {}", e.getMessage());
        }

        // Send refund notification
        try {
            NotificationDto notification = NotificationDto.builder()
                    .userId(payment.getUserId())
                    .subject("Refund Processed")
                    .message(String.format("Refund of $%.2f for order #%d has been processed.",
                            payment.getAmount(), payment.getOrderId()))
                    .type("EMAIL")
                    .referenceId(String.valueOf(payment.getOrderId()))
                    .referenceType("REFUND")
                    .build();
            notificationClient.sendNotification(notification);
        } catch (Exception e) {
            log.warn("Could not send refund notification: {}", e.getMessage());
        }

        log.info("Payment {} refunded for order {}", id, payment.getOrderId());
        return mapToResponse(refunded);
    }

    /**
     * Simulates payment gateway processing.
     * In production, integrate with Stripe, Razorpay, PayPal, etc.
     * Returns true 90% of the time to simulate success.
     */
    private boolean processPaymentGateway(PaymentRequest request) {
        log.info("Processing payment via gateway for order {}, method: {}, amount: {}",
                request.getOrderId(), request.getPaymentMethod(), request.getAmount());
        // COD always succeeds
        if ("COD".equalsIgnoreCase(request.getPaymentMethod())) return true;
        // Simulate 90% success rate
        return Math.random() > 0.10;
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .status(payment.getStatus().name())
                .transactionId(payment.getTransactionId())
                .paymentMethod(payment.getPaymentMethod() != null ? payment.getPaymentMethod().name() : null)
                .failureReason(payment.getFailureReason())
                .paidAt(payment.getPaidAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
