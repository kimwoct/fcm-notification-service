package com.octopus.fcm.service;

import com.octopus.fcm.dto.FcmTokenDTO;
import com.octopus.fcm.dto.FcmTokenPageDTO;
import com.octopus.fcm.entity.FcmToken;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface FcmTokenService {
    
    // Token Management
    FcmToken addOrUpdateFcmToken(String username, String fcmToken, String deviceInfo, Map<String, String> topics);
    
    Optional<FcmToken> getFcmToken(Integer id);
    
    Optional<FcmToken> getFcmTokenByToken(String fcmToken);
    
    List<FcmToken> getTokensByUsername(String username);
    
    List<FcmToken> getActiveTokensByUsername(String username);
    
    List<FcmToken> getAllActiveTokens();
    
    FcmTokenPageDTO getAllActiveTokensPaged(int pageNum, int pageSize);
    
    // Token Lifecycle
    void removeFcmToken(Integer id);
    
    void removeFcmTokenByDevice(String username, String deviceInfo);
    
    void deactivateToken(Integer id);
    
    void activateToken(Integer id);
    
    void deactivateAllTokensByUsername(String username);
    
    // Topic Management
    void updateTopics(Integer id, List<String> topics);
    
    void subscribeToTopic(Integer id, String topic);
    
    void unsubscribeFromTopic(Integer id, String topic);
    
    // Bulk Operations
    void bulkResubscribeAllTopics();
    
    void generateTopicsForAllUsers();
    
    // Statistics
    long countActiveTokens();
    
    long countActiveTokensByUsername(String username);
}
