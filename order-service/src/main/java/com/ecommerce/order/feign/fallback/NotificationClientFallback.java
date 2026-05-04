package com.ecommerce.order.feign.fallback;

import com.ecommerce.common.dto.NotificationDto;
import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.order.feign.NotificationClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class NotificationClientFallback implements NotificationClient {

    @Override
    public ApiResponse<Void> sendNotification(NotificationDto notificationDto) {
        log.warn("Fallback: notification service unavailable. Could not send notification to user {}",
                notificationDto.getUserId());
        return ApiResponse.error("Notification service unavailable");
    }
}
