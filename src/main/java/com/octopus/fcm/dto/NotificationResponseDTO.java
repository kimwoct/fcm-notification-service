package com.octopus.fcm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDTO {
    
    private boolean success;
    private String messageId;
    private String errorMessage;
    private String token;
    private String topic;
}
