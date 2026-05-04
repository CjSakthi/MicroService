package com.ecommerce.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private Long userId;
    private String email;
    private String subject;
    private String message;
    private String type; // EMAIL, SMS, PUSH
    private String referenceId;
    private String referenceType; // ORDER, PAYMENT, etc.
}
