package com.ecommerce.payment.feign;

import com.ecommerce.common.dto.NotificationDto;
import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.payment.feign.fallback.NotificationClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification-service", fallback = NotificationClientFallback.class)
public interface NotificationClient {

    @PostMapping("/api/v1/notifications/send")
    ApiResponse<Void> sendNotification(@RequestBody NotificationDto notificationDto);
}
