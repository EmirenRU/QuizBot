package org.emiren.exambot.repository;

import org.emiren.exambot.model.Submission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository extends CrudRepository<Submission,Long> {

    @Query("SELECT sb FROM Submission sb WHERE sb.submissionId IN (:submissionIds)")
    public Optional<List<Submission>> findBySubmissionIds(List<Long> submissionIds);

    @EntityGraph(attributePaths = {"user", "question", "questionSet"})
    @Query("SELECT s FROM Submission s")
    List<Submission> findAll();
}
