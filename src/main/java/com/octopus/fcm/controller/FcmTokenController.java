package com.octopus.fcm.controller;

import com.octopus.fcm.dto.*;
import com.octopus.fcm.entity.FcmToken;
import com.octopus.fcm.service.FcmNotificationService;
import com.octopus.fcm.service.FcmTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/tokens")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "FCM Token Management", description = "APIs for managing Firebase Cloud Messaging tokens")
public class FcmTokenController {

    private final FcmTokenService fcmTokenService;
    private final FcmNotificationService notificationService;

    @Operation(summary = "Register or update FCM token")
    @PostMapping
    public ResponseEntity<FcmTokenDTO> registerToken(
            @RequestParam String username,
            @RequestParam String fcmToken,
            @RequestParam(required = false) String deviceInfo,
            @RequestBody(required = false) Map<String, String> topics) {
        
        log.info("Registering FCM token for user: {}", username);
        FcmToken token = fcmTokenService.addOrUpdateFcmToken(username, fcmToken, deviceInfo, topics);
        return ResponseEntity.status(HttpStatus.CREATED).body(convertToDTO(token));
    }

    @Operation(summary = "Get FCM token by ID")
    @GetMapping("/{id}")
    public ResponseEntity<FcmTokenDTO> getTokenById(
            @Parameter(description = "Token ID") @PathVariable Integer id) {
        
        Optional<FcmToken> token = fcmTokenService.getFcmToken(id);
        return token.map(t -> ResponseEntity.ok(convertToDTO(t)))
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Get tokens by username")
    @GetMapping("/user/{username}")
    public ResponseEntity<List<FcmTokenDTO>> getTokensByUsername(
            @Parameter(description = "Username") @PathVariable String username) {
        
        List<FcmToken> tokens = fcmTokenService.getTokensByUsername(username);
        List<FcmTokenDTO> dtos = tokens.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @Operation(summary = "Get active tokens by username")
    @GetMapping("/user/{username}/active")
    public ResponseEntity<List<FcmTokenDTO>> getActiveTokensByUsername(
            @Parameter(description = "Username") @PathVariable String username) {
        
        List<FcmToken> tokens = fcmTokenService.getActiveTokensByUsername(username);
        List<FcmTokenDTO> dtos = tokens.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @Operation(summary = "Get all active tokens with pagination")
    @GetMapping("/all/active")
    public ResponseEntity<FcmTokenPageDTO> getAllActiveTokensPaged(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "50") int pageSize) {
        
        FcmTokenPageDTO result = fcmTokenService.getAllActiveTokensPaged(pageNum, pageSize);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Delete FCM token")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteToken(
            @Parameter(description = "Token ID") @PathVariable Integer id) {
        
        fcmTokenService.removeFcmToken(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Delete FCM token by device")
    @DeleteMapping("/device")
    public ResponseEntity<Void> deleteTokenByDevice(
            @RequestParam String username,
            @RequestParam String deviceInfo) {
        
        fcmTokenService.removeFcmTokenByDevice(username, deviceInfo);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Deactivate FCM token")
    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivateToken(
            @Parameter(description = "Token ID") @PathVariable Integer id) {
        
        fcmTokenService.deactivateToken(id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Activate FCM token")
    @PostMapping("/{id}/activate")
    public ResponseEntity<Void> activateToken(
            @Parameter(description = "Token ID") @PathVariable Integer id) {
        
        fcmTokenService.activateToken(id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Deactivate all tokens for user")
    @PostMapping("/deactivateAll")
    public ResponseEntity<Void> deactivateAllTokens(
            @RequestParam String username) {
        
        fcmTokenService.deactivateAllTokensByUsername(username);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Update token topics")
    @PutMapping("/{id}/topics")
    public ResponseEntity<Void> updateTopics(
            @Parameter(description = "Token ID") @PathVariable Integer id,
            @Valid @RequestBody TopicUpdateRequestDTO request) {
        
        fcmTokenService.updateTopics(id, request.getTopics());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Subscribe token to topic")
    @PostMapping("/{id}/subscribe")
    public ResponseEntity<Void> subscribeToTopic(
            @Parameter(description = "Token ID") @PathVariable Integer id,
            @RequestParam String topic) {
        
        fcmTokenService.subscribeToTopic(id, topic);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Unsubscribe token from topic")
    @PostMapping("/{id}/unsubscribe")
    public ResponseEntity<Void> unsubscribeFromTopic(
            @Parameter(description = "Token ID") @PathVariable Integer id,
            @RequestParam String topic) {
        
        fcmTokenService.unsubscribeFromTopic(id, topic);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Bulk resubscribe all tokens to topics")
    @PostMapping("/bulkResubscribe")
    public ResponseEntity<Void> bulkResubscribe() {
        
        fcmTokenService.bulkResubscribeAllTopics();
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Generate topics for all users")
    @PostMapping("/generateTopics")
    public ResponseEntity<Void> generateTopicsForAllUsers() {
        
        fcmTokenService.generateTopicsForAllUsers();
        return ResponseEntity.ok().build();
    }

    private FcmTokenDTO convertToDTO(FcmToken token) {
        List<String> topicsList = Collections.emptyList();
        if (token.getTopics() != null && !token.getTopics().isEmpty()) {
            topicsList = Arrays.asList(token.getTopics().split(","));
        }
        
        return FcmTokenDTO.builder()
                .id(token.getId())
                .username(token.getUsername())
                .fcmToken(token.getFcmToken())
                .topics(topicsList)
                .deviceInfo(token.getDeviceInfo())
                .isActive(token.isActive())
                .createDate(token.getCreateDate())
                .updateDate(token.getUpdateDate())
                .lastUsedDate(token.getLastUsedDate())
                .build();
    }
}
