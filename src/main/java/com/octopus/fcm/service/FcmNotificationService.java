package com.octopus.fcm.service;

import com.octopus.fcm.dto.NotificationRequestDTO;
import com.octopus.fcm.dto.NotificationResponseDTO;

import java.util.List;

public interface FcmNotificationService {
    
    NotificationResponseDTO sendToToken(NotificationRequestDTO request);
    
    NotificationResponseDTO sendToTopic(NotificationRequestDTO request);
    
    List<NotificationResponseDTO> sendToMultipleTokens(List<NotificationRequestDTO> requests);
    
    NotificationResponseDTO broadcastToTopic(String topic, String title, String body, String imageUrl);
    
    void subscribeToTopic(List<String> tokens, String topic);
    
    void unsubscribeFromTopic(List<String> tokens, String topic);
}
