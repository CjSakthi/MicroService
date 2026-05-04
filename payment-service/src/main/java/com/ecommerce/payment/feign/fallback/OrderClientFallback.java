package com.ecommerce.payment.feign.fallback;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.payment.feign.OrderClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class OrderClientFallback implements OrderClient {
    @Override
    public ApiResponse<Map<String, Object>> updateOrderStatus(Long id, String status) {
        log.warn("Fallback: order-service unavailable, cannot update order {} to {}", id, status);
        return ApiResponse.error("Order service unavailable");
    }
}
