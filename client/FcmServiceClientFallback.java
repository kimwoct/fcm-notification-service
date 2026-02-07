package com.octopus.scenario.client;

import com.octopus.scenario.dto.fcm.FcmTokenDTO;
import com.octopus.scenario.dto.fcm.FcmTokenPageDTO;
import com.octopus.scenario.dto.fcm.NotificationRequestDTO;
import com.octopus.scenario.dto.fcm.NotificationResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class FcmServiceClientFallback implements FcmServiceClient {

    @Override
    public FcmTokenDTO registerToken(String username, String fcmToken, String deviceInfo, Map<String, String> topics) {
        log.error("Fallback: Failed to register FCM token for user: {}", username);
        return null;
    }

    @Override
    public FcmTokenDTO getTokenById(Integer id) {
        log.error("Fallback: Failed to get FCM token by id: {}", id);
        return null;
    }

    @Override
    public List<FcmTokenDTO> getTokensByUsername(String username) {
        log.error("Fallback: Failed to get FCM tokens for user: {}", username);
        return Collections.emptyList();
    }

    @Override
    public List<FcmTokenDTO> getActiveTokensByUsername(String username) {
        log.error("Fallback: Failed to get active FCM tokens for user: {}", username);
        return Collections.emptyList();
    }

    @Override
    public FcmTokenPageDTO getAllActiveTokensPaged(int pageNum, int pageSize) {
        log.error("Fallback: Failed to get all active FCM tokens");
        return FcmTokenPageDTO.builder()
                .tokens(Collections.emptyList())
                .totalElements(0)
                .totalPages(0)
                .build();
    }

    @Override
    public void deleteToken(Integer id) {
        log.error("Fallback: Failed to delete FCM token: {}", id);
    }

    @Override
    public void deleteTokenByDevice(String username, String deviceInfo) {
        log.error("Fallback: Failed to delete FCM token for device: {}", deviceInfo);
    }

    @Override
    public void deactivateToken(Integer id) {
        log.error("Fallback: Failed to deactivate FCM token: {}", id);
    }

    @Override
    public void activateToken(Integer id) {
        log.error("Fallback: Failed to activate FCM token: {}", id);
    }

    @Override
    public void deactivateAllTokens(String username) {
        log.error("Fallback: Failed to deactivate all FCM tokens for user: {}", username);
    }

    @Override
    public void updateTopics(Integer id, List<String> topics) {
        log.error("Fallback: Failed to update topics for FCM token: {}", id);
    }

    @Override
    public void subscribeToTopic(Integer id, String topic) {
        log.error("Fallback: Failed to subscribe FCM token {} to topic: {}", id, topic);
    }

    @Override
    public void unsubscribeFromTopic(Integer id, String topic) {
        log.error("Fallback: Failed to unsubscribe FCM token {} from topic: {}", id, topic);
    }

    @Override
    public NotificationResponseDTO sendToToken(NotificationRequestDTO request) {
        log.error("Fallback: Failed to send notification to token");
        return NotificationResponseDTO.builder()
                .success(false)
                .errorMessage("FCM service unavailable")
                .build();
    }

    @Override
    public NotificationResponseDTO sendToTopic(NotificationRequestDTO request) {
        log.error("Fallback: Failed to send notification to topic");
        return NotificationResponseDTO.builder()
                .success(false)
                .errorMessage("FCM service unavailable")
                .build();
    }

    @Override
    public NotificationResponseDTO broadcast(String topic, String title, String body, String imageUrl) {
        log.error("Fallback: Failed to broadcast notification to topic: {}", topic);
        return NotificationResponseDTO.builder()
                .success(false)
                .errorMessage("FCM service unavailable")
                .build();
    }
}
