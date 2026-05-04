package com.ecommerce.cart.feign;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.cart.feign.fallback.ProductClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "product-service", fallback = ProductClientFallback.class)
public interface ProductClient {

    @GetMapping("/api/v1/products/{id}")
    ApiResponse<Map<String, Object>> getProductById(@PathVariable Long id);

    @GetMapping("/api/v1/products/{id}/stock/check")
    ApiResponse<Boolean> checkStock(@PathVariable Long id, @RequestParam int quantity);
}
