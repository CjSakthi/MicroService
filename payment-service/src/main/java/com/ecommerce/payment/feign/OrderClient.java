package com.ecommerce.payment.feign;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.payment.feign.fallback.OrderClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "order-service", fallback = OrderClientFallback.class)
public interface OrderClient {

    @PatchMapping("/api/v1/orders/{id}/status")
    ApiResponse<Map<String, Object>> updateOrderStatus(@PathVariable Long id, @RequestParam String status);
}
