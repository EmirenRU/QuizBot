package org.emiren.exambot.repository;

import org.emiren.exambot.model.Question;
import org.emiren.exambot.model.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionRepository extends CrudRepository<Question, Long> {

//    public Optional<List<Question>> getAllQuestions();
    List<Question> findAll();

    Question findQuestionByQuestionId(Long questionId);

    @Query("SELECT q FROM Question q LEFT JOIN FETCH q.test WHERE q.test.id = :testId")
    List<Question> findAllByTest(Long testId);

}
