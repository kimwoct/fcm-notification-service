package com.octopus.fcm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FcmTokenDTO {
    
    private Integer id;
    private String username;
    private String fcmToken;
    private List<String> topics;
    private String deviceInfo;
    private Boolean isActive;
    private Instant createDate;
    private Instant updateDate;
    private Instant lastUsedDate;
}
