package com.octopus.fcm.controller;

import com.octopus.fcm.dto.NotificationRequestDTO;
import com.octopus.fcm.dto.NotificationResponseDTO;
import com.octopus.fcm.dto.SubscribeRequestDTO;
import com.octopus.fcm.service.FcmNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "FCM Notifications", description = "APIs for sending Firebase Cloud Messaging notifications")
public class NotificationController {

    private final FcmNotificationService notificationService;

    @Operation(summary = "Send notification to specific token")
    @PostMapping("/send/token")
    public ResponseEntity<NotificationResponseDTO> sendToToken(
            @Valid @RequestBody NotificationRequestDTO request) {
        
        log.info("Sending notification to token: {}", request.getToken());
        NotificationResponseDTO response = notificationService.sendToToken(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Send notification to topic")
    @PostMapping("/send/topic")
    public ResponseEntity<NotificationResponseDTO> sendToTopic(
            @Valid @RequestBody NotificationRequestDTO request) {
        
        log.info("Sending notification to topic: {}", request.getTopic());
        NotificationResponseDTO response = notificationService.sendToTopic(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Send notifications to multiple tokens")
    @PostMapping("/send/multiple")
    public ResponseEntity<List<NotificationResponseDTO>> sendToMultipleTokens(
            @Valid @RequestBody List<NotificationRequestDTO> requests) {
        
        log.info("Sending notifications to {} tokens", requests.size());
        List<NotificationResponseDTO> responses = notificationService.sendToMultipleTokens(requests);
        return ResponseEntity.ok(responses);
    }

    @Operation(summary = "Broadcast notification to topic")
    @PostMapping("/broadcast")
    public ResponseEntity<NotificationResponseDTO> broadcast(
            @RequestParam String topic,
            @RequestParam String title,
            @RequestParam String body,
            @RequestParam(required = false) String imageUrl) {
        
        log.info("Broadcasting to topic: {}", topic);
        NotificationResponseDTO response = notificationService.broadcastToTopic(topic, title, body, imageUrl);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Subscribe tokens to topic")
    @PostMapping("/subscribe")
    public ResponseEntity<Void> subscribeToTopic(
            @Valid @RequestBody SubscribeRequestDTO request) {
        
        log.info("Subscribing {} tokens to topic: {}", request.getTokens().size(), request.getTopic());
        notificationService.subscribeToTopic(request.getTokens(), request.getTopic());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Unsubscribe tokens from topic")
    @PostMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribeFromTopic(
            @Valid @RequestBody SubscribeRequestDTO request) {
        
        log.info("Unsubscribing {} tokens from topic: {}", request.getTokens().size(), request.getTopic());
        notificationService.unsubscribeFromTopic(request.getTokens(), request.getTopic());
        return ResponseEntity.ok().build();
    }
}
