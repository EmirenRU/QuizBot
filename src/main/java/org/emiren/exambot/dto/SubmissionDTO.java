package org.emiren.exambot.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SubmissionDTO {
    private Long id;
    private Long userId;
    private String selectedOptionId;
    private Long questionId;
    private Boolean isCorrect;
    private Double decisionTime;
    private LocalDateTime submittedAt;
}
