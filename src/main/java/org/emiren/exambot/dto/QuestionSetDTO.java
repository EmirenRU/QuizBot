package org.emiren.exambot.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
public class QuestionSetDTO {
    private String hashCode;
    private String name;
    private List<QuestionDTO> questionDTOs  = new ArrayList<>();
}
