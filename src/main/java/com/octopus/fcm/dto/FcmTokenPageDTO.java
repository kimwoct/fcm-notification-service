package com.octopus.fcm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FcmTokenPageDTO {
    
    private String status;
    private String message;
    private List<FcmTokenDTO> tokens;
    private int currentPage;
    private int totalPages;
    private long totalElements;
    private int pageSize;
}
