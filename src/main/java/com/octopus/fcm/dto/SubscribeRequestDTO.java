package com.octopus.fcm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscribeRequestDTO {

    @NotBlank(message = "Topic is required")
    private String topic;

    @NotEmpty(message = "At least one token is required")
    private List<String> tokens;
}
