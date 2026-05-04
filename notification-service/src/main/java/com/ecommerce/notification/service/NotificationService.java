package com.ecommerce.notification.service;

import com.ecommerce.common.dto.NotificationDto;
import com.ecommerce.notification.entity.Notification;
import com.ecommerce.notification.entity.NotificationStatus;
import com.ecommerce.notification.entity.NotificationType;
import com.ecommerce.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;

    public Notification sendNotification(NotificationDto dto) {
        NotificationType type;
        try {
            type = NotificationType.valueOf(dto.getType() != null ? dto.getType() : "EMAIL");
        } catch (IllegalArgumentException e) {
            type = NotificationType.EMAIL;
        }

        Notification notification = Notification.builder()
                .userId(dto.getUserId())
                .email(dto.getEmail())
                .subject(dto.getSubject())
                .message(dto.getMessage())
                .type(type)
                .referenceId(dto.getReferenceId())
                .referenceType(dto.getReferenceType())
                .status(NotificationStatus.PENDING)
                .build();

        Notification saved = notificationRepository.save(notification);

        // Process based on type
        switch (type) {
            case EMAIL -> sendEmail(saved);
            case SMS -> sendSms(saved);
            case PUSH -> sendPushNotification(saved);
        }

        return notificationRepository.save(saved);
    }

    private void sendEmail(Notification notification) {
        if (notification.getEmail() == null || notification.getEmail().isBlank()) {
            log.info("No email address provided for notification {}. Logging instead.", notification.getId());
            logNotification(notification);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(notification.getEmail());
            message.setSubject(notification.getSubject());
            message.setText(notification.getMessage());
            mailSender.send(message);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            log.info("Email sent to {} for notification {}", notification.getEmail(), notification.getId());
        } catch (Exception e) {
            log.error("Failed to send email for notification {}: {}", notification.getId(), e.getMessage());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setFailureReason(e.getMessage());
        }
    }

    private void sendSms(Notification notification) {
        // SMS integration placeholder (e.g., Twilio)
        log.info("[SMS] To userId={} | Message: {}", notification.getUserId(), notification.getMessage());
        notification.setStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
    }

    private void sendPushNotification(Notification notification) {
        // Push notification placeholder (e.g., Firebase FCM)
        log.info("[PUSH] To userId={} | Subject: {} | Message: {}",
                notification.getUserId(), notification.getSubject(), notification.getMessage());
        notification.setStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
    }

    private void logNotification(Notification notification) {
        log.info("[NOTIFICATION-LOG] userId={} | subject={} | message={}",
                notification.getUserId(), notification.getSubject(), notification.getMessage());
        notification.setStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<Notification> getNotificationsByUserId(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }
}
