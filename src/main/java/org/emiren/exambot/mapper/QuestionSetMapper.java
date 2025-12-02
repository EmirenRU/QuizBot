package org.emiren.exambot.mapper;

import org.emiren.exambot.dto.QuestionSetDTO;
import org.emiren.exambot.model.QuestionSet;

public class QuestionSetMapper {
    public static QuestionSetDTO toQuestionSetDTO(QuestionSet questionSet){
        return QuestionSetDTO.builder()
                .hashCode(questionSet.getHashCode())
                .name(questionSet.getName())
                .questionDTOs(questionSet.getQuestions().stream().map(QuestionMapper::toQuestionDTO).toList())
                .build();
    }
}
