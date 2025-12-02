package org.emiren.exambot.mapper;

import org.emiren.exambot.dto.QuestionDTO;
import org.emiren.exambot.model.Question;

public class QuestionMapper {
    public static QuestionDTO toQuestionDTO(Question question){
        return QuestionDTO.builder()
                .questionText(question.getQuestionText())
                .id(question.getQuestionId())
                .build();
    }
}
