package com.octopus.fcm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicUpdateRequestDTO {

    @NotNull(message = "Topics list is required")
    private List<String> topics;
}
