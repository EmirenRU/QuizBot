package org.emiren.exambot.repository;

import org.emiren.exambot.model.QuestionSet;
import org.emiren.exambot.model.Test;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionSetRepository extends CrudRepository<QuestionSet, Long> {

    Optional<QuestionSet> findByHashCode(String hashCode);

    @Query("SELECT qs FROM QuestionSet qs")
    List<QuestionSet> findAll();

    @Query(
            """
            SELECT qs FROM QuestionSet qs
            LEFT JOIN FETCH qs.questions
            JOIN FETCH qs.createdBy
            WHERE qs.createdBy.userId = :userId
            ORDER BY qs.createdAt DESC
            LIMIT 1
            """
    )
    QuestionSet getQuestionSetByUserId(@Param("userId") Long userId);

    @Modifying
    @Transactional
    @Query("""
            UPDATE QuestionSet qs
            SET qs.isCompleted = true
            WHERE qs.id = :questionSetId
          """)
    void updateQuestionSetToTrue(Long questionSetId);

    @Query("""
            SELECT qs
            FROM QuestionSet qs
            JOIN FETCH qs.createdBy
            WHERE qs.createdBy.userId = :userId
            ORDER BY qs.createdAt DESC
            LIMIT 1
          """)
    QuestionSet findByUserId(Long userId);

    @Query("""
        SELECT qs FROM QuestionSet qs 
        JOIN FETCH qs.questions
            """)
    QuestionSet getQuestionSetByUserIdAndTest(Long userId, Test test);
}