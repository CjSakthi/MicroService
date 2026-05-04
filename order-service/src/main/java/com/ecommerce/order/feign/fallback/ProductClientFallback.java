package com.ecommerce.order.feign.fallback;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.order.feign.ProductClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class ProductClientFallback implements ProductClient {

    @Override
    public ApiResponse<Map<String, Object>> getProductById(Long id) {
        log.warn("Fallback: product service unavailable for id {}", id);
        return ApiResponse.error("Product service unavailable");
    }

    @Override
    public ApiResponse<Boolean> checkStock(Long id, int quantity) {
        log.warn("Fallback: cannot check stock for product {}", id);
        return ApiResponse.error("Product service unavailable");
    }

    @Override
    public ApiResponse<Map<String, Object>> updateStock(Long id, int quantity) {
        log.warn("Fallback: cannot update stock for product {}", id);
        return ApiResponse.error("Product service unavailable");
    }
}
