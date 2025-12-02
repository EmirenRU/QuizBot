package org.emiren.exambot.service;

import org.emiren.exambot.model.Submission;

import java.util.List;

public interface SubmissionService {

    List<Submission> getSubmissionsBySubmissionIds(List<Long> ids);

    boolean saveSubmission(Long userId, Long qsId ,Long qid, String answerText, long decisionMs);

    List<Submission> findAll();
}
