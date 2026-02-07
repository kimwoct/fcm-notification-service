package com.octopus.scenario.client;

import com.octopus.scenario.dto.fcm.FcmTokenDTO;
import com.octopus.scenario.dto.fcm.FcmTokenPageDTO;
import com.octopus.scenario.dto.fcm.NotificationRequestDTO;
import com.octopus.scenario.dto.fcm.NotificationResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(
    name = "fcm-notification-service",
    url = "${fcm.service.url:http://localhost:8082}",
    fallback = FcmServiceClientFallback.class
)
public interface FcmServiceClient {

    // Token Management
    @PostMapping("/api/v1/tokens")
    FcmTokenDTO registerToken(
            @RequestParam String username,
            @RequestParam String fcmToken,
            @RequestParam(required = false) String deviceInfo,
            @RequestBody(required = false) Map<String, String> topics);

    @GetMapping("/api/v1/tokens/{id}")
    FcmTokenDTO getTokenById(@PathVariable Integer id);

    @GetMapping("/api/v1/tokens/user/{username}")
    List<FcmTokenDTO> getTokensByUsername(@PathVariable String username);

    @GetMapping("/api/v1/tokens/user/{username}/active")
    List<FcmTokenDTO> getActiveTokensByUsername(@PathVariable String username);

    @GetMapping("/api/v1/tokens/all/active")
    FcmTokenPageDTO getAllActiveTokensPaged(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "50") int pageSize);

    @DeleteMapping("/api/v1/tokens/{id}")
    void deleteToken(@PathVariable Integer id);

    @DeleteMapping("/api/v1/tokens/device")
    void deleteTokenByDevice(
            @RequestParam String username,
            @RequestParam String deviceInfo);

    @PostMapping("/api/v1/tokens/{id}/deactivate")
    void deactivateToken(@PathVariable Integer id);

    @PostMapping("/api/v1/tokens/{id}/activate")
    void activateToken(@PathVariable Integer id);

    @PostMapping("/api/v1/tokens/deactivateAll")
    void deactivateAllTokens(@RequestParam String username);

    // Topic Management
    @PutMapping("/api/v1/tokens/{id}/topics")
    void updateTopics(@PathVariable Integer id, @RequestBody List<String> topics);

    @PostMapping("/api/v1/tokens/{id}/subscribe")
    void subscribeToTopic(@PathVariable Integer id, @RequestParam String topic);

    @PostMapping("/api/v1/tokens/{id}/unsubscribe")
    void unsubscribeFromTopic(@PathVariable Integer id, @RequestParam String topic);

    // Notifications
    @PostMapping("/api/v1/notifications/send/token")
    NotificationResponseDTO sendToToken(@RequestBody NotificationRequestDTO request);

    @PostMapping("/api/v1/notifications/send/topic")
    NotificationResponseDTO sendToTopic(@RequestBody NotificationRequestDTO request);

    @PostMapping("/api/v1/notifications/broadcast")
    NotificationResponseDTO broadcast(
            @RequestParam String topic,
            @RequestParam String title,
            @RequestParam String body,
            @RequestParam(required = false) String imageUrl);
}
