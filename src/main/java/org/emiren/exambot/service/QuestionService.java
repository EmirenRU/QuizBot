package org.emiren.exambot.service;

import org.emiren.exambot.dto.QuestionSetDTO;
import org.emiren.exambot.model.Question;
import org.emiren.exambot.model.QuestionSet;
import org.emiren.exambot.model.Test;

import java.util.List;

public interface QuestionService {
    QuestionSetDTO getQuestionSetByHashCode(String hashCode);
    QuestionSet generateQuestionSetByHashCode(Long userId, String hashCode, Test test);
    QuestionSet getQuestionSetByUserId(Long userId);
    Question getQuestionById(Long idx);
    Question findQuestionByQuestionId(long qid);
    void setIsCompleteToTrue(Long questionSetId);
    QuestionSet findQuestionSetByUserId(Long userId);

    List<Question> findAll();

    List<QuestionSet> findAllQuestionSet();

    void saveQuestion(Question q);

    QuestionSet findQuestionSetById(Long qsId);

    QuestionSet getQuestionSetByUserIdAndTest(Long userId, Test test);

    void saveQuestionSetByHashCode(Long userId, String val);
}
