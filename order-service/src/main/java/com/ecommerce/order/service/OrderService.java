package com.ecommerce.order.service;

import com.ecommerce.common.dto.NotificationDto;
import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.common.exception.ServiceUnavailableException;
import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.order.dto.*;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.feign.NotificationClient;
import com.ecommerce.order.feign.ProductClient;
import com.ecommerce.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final NotificationClient notificationClient;

    public OrderResponse createOrder(CreateOrderRequest request) {
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemReq : request.getItems()) {
            ApiResponse<Map<String, Object>> productResponse = productClient.getProductById(itemReq.getProductId());
            if (!productResponse.isSuccess() || productResponse.getData() == null) {
                throw new ServiceUnavailableException("Could not fetch product: " + itemReq.getProductId());
            }

            Map<String, Object> product = productResponse.getData();

            ApiResponse<Boolean> stockCheck = productClient.checkStock(itemReq.getProductId(), itemReq.getQuantity());
            if (!stockCheck.isSuccess() || Boolean.FALSE.equals(stockCheck.getData())) {
                throw new BadRequestException("Insufficient stock for product: " + product.get("name"));
            }

            BigDecimal price = new BigDecimal(product.get("price").toString());
            String productName = (String) product.get("name");
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .productId(itemReq.getProductId())
                    .productName(productName)
                    .quantity(itemReq.getQuantity())
                    .price(price)
                    .build();
            orderItems.add(item);
        }

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(request.getUserId())
                .status(OrderStatus.PENDING)
                .totalAmount(totalAmount)
                .shippingAddress(request.getShippingAddress())
                .notes(request.getNotes())
                .build();

        // Set bidirectional reference
        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.setItems(orderItems);

        Order saved = orderRepository.save(order);

        // Deduct stock for each item
        for (OrderItemRequest itemReq : request.getItems()) {
            try {
                productClient.updateStock(itemReq.getProductId(), -itemReq.getQuantity());
            } catch (Exception e) {
                log.warn("Could not update stock for product {}: {}", itemReq.getProductId(), e.getMessage());
            }
        }

        // Send notification (non-blocking, best effort)
        try {
            NotificationDto notification = NotificationDto.builder()
                    .userId(request.getUserId())
                    .subject("Order Confirmed: " + saved.getOrderNumber())
                    .message("Your order " + saved.getOrderNumber() + " has been placed successfully. Total: $" + totalAmount)
                    .type("EMAIL")
                    .referenceId(saved.getOrderNumber())
                    .referenceType("ORDER")
                    .build();
            notificationClient.sendNotification(notification);
        } catch (Exception e) {
            log.warn("Could not send order notification: {}", e.getMessage());
        }

        log.info("Order created: {} for user {}", saved.getOrderNumber(), request.getUserId());
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", id));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByOrderNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderNumber", orderNumber));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public OrderResponse updateOrderStatus(Long id, String status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", id));

        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid order status: " + status);
        }

        order.setStatus(newStatus);
        Order updated = orderRepository.save(order);

        // Notify user of status change
        try {
            NotificationDto notification = NotificationDto.builder()
                    .userId(order.getUserId())
                    .subject("Order Status Update: " + order.getOrderNumber())
                    .message("Your order " + order.getOrderNumber() + " status has been updated to: " + newStatus)
                    .type("EMAIL")
                    .referenceId(order.getOrderNumber())
                    .referenceType("ORDER")
                    .build();
            notificationClient.sendNotification(notification);
        } catch (Exception e) {
            log.warn("Could not send status update notification: {}", e.getMessage());
        }

        log.info("Order {} status updated to {}", id, newStatus);
        return mapToResponse(updated);
    }

    public OrderResponse cancelOrder(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", id));

        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new BadRequestException("Cannot cancel order in status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);

        // Restore stock
        for (OrderItem item : order.getItems()) {
            try {
                productClient.updateStock(item.getProductId(), item.getQuantity());
            } catch (Exception e) {
                log.warn("Could not restore stock for product {}: {}", item.getProductId(), e.getMessage());
            }
        }

        Order cancelled = orderRepository.save(order);
        log.info("Order {} cancelled", id);
        return mapToResponse(cancelled);
    }

    private String generateOrderNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = new Random().nextInt(9000) + 1000;
        return "ORD-" + timestamp + "-" + random;
    }

    private OrderResponse mapToResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> OrderItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .price(item.getPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .status(order.getStatus().name())
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .notes(order.getNotes())
                .items(itemResponses)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
