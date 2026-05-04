package com.ecommerce.cart.feign.fallback;

import com.ecommerce.cart.feign.ProductClient;
import com.ecommerce.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class ProductClientFallback implements ProductClient {

    @Override
    public ApiResponse<Map<String, Object>> getProductById(Long id) {
        log.warn("Product service unavailable for product id: {}", id);
        return ApiResponse.error("Product service is currently unavailable");
    }

    @Override
    public ApiResponse<Boolean> checkStock(Long id, int quantity) {
        log.warn("Product service unavailable for stock check, product id: {}", id);
        return ApiResponse.error("Product service is currently unavailable");
    }
}
