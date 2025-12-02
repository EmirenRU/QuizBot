package org.emiren.exambot.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.emiren.exambot.model.Question;
import org.emiren.exambot.model.QuestionSet;
import org.emiren.exambot.model.Submission;
import org.emiren.exambot.model.User;
import org.emiren.exambot.repository.SubmissionRepository;
import org.emiren.exambot.service.QuestionService;
import org.emiren.exambot.service.SubmissionService;
import org.emiren.exambot.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
@Slf4j
public class SubmissionServiceImpl implements SubmissionService {
    private final SubmissionRepository submissionRepository;
    private final UserService userService;
    private final QuestionService questionService;


    @Autowired
    public SubmissionServiceImpl(SubmissionRepository submissionRepository, UserService userService, QuestionService questionService) {
        this.submissionRepository = submissionRepository;
        this.userService = userService;
        this.questionService = questionService;
    }

    @Override
    public List<Submission> getSubmissionsBySubmissionIds(List<Long> ids) {
        return submissionRepository.findBySubmissionIds(ids).orElse(null);
    }

    @Override
    public boolean saveSubmission(Long userId, Long qsId, Long qid, String answerText, long decisionMs) {
        try {
            User user = userService.findByUserId(userId.toString());
            Question question = questionService.findQuestionByQuestionId(qid);
            QuestionSet qs = questionService.findQuestionSetById(qsId);

            Submission submission = Submission.builder()
                    .user(user)
                    .question(question)
                    .decisionTime(decisionMs / 1000.0)
                    .questionSet(qs)
                    .submittedAt(LocalDateTime.now())
                    .selectedText(answerText)
                    .build();

            submissionRepository.save(submission);
            return true;
        } catch (Exception e) {
            log.error(e.getMessage());
            return false;
        }
    }

    @Transactional(readOnly = true)
    @Override
    public List<Submission> findAll() {
        return submissionRepository.findAll();
    }
}
