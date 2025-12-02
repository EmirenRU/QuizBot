package org.emiren.exambot.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.emiren.exambot.dto.QuestionSetDTO;
import org.emiren.exambot.mapper.QuestionSetMapper;
import org.emiren.exambot.model.*;
import org.emiren.exambot.repository.QuestionRepository;
import org.emiren.exambot.repository.QuestionSetRepository;
import org.emiren.exambot.service.QuestionService;
import org.emiren.exambot.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@Transactional
public class QuestionServiceImpl implements QuestionService {
    private final QuestionSetRepository questionSetRepository;
    private final QuestionRepository questionRepository;
    private final UserService userService;

    @Autowired
    public QuestionServiceImpl(QuestionSetRepository questionSetRepository, QuestionRepository questionRepository, UserService userService) {
        this.questionSetRepository = questionSetRepository;
        this.questionRepository = questionRepository;
        this.userService = userService;
    }

    @Override
    public QuestionSetDTO getQuestionSetByHashCode(String hashCode) {
        return questionSetRepository.findByHashCode(hashCode).map(QuestionSetMapper::toQuestionSetDTO).orElse(null);
    }

    @Override
    public QuestionSet generateQuestionSetByHashCode(Long userId, String hashCode, Test test) {
        List<Question> questions = questionRepository.findAllByTest(test.getId());

        if (!questions.isEmpty()) {
            Collections.shuffle(questions, new Random(hashCode.hashCode()));
        }

        QuestionSet questionSet = questionSetRepository.findByHashCode(hashCode).orElse(null);
        if (questionSet == null){
            questionSet = QuestionSet.builder()
                    .hashCode(hashCode)
                    .createdBy(userService.findByUserId(userId.toString()))
                    .createdAt(LocalDateTime.now())
                    .questions(questions)
                    .build();

        } else {
            questionSet.setHashCode(hashCode);
            questionSet.setCreatedBy(userService.findByUserId(userId.toString()));
            questionSet.setQuestions(questions);
        }

        questionSetRepository.save(questionSet);

        return questionSet;
    }

    @Override
    public QuestionSet getQuestionSetByUserId(Long userId) {
        return questionSetRepository.getQuestionSetByUserId(userId);
    }

    @Override
    public Question getQuestionById(Long idx) {
        return questionRepository.findQuestionByQuestionId(idx);
    }

    @Override
    public Question findQuestionByQuestionId(long qid) {
        return questionRepository.findQuestionByQuestionId(qid);
    }

    @Override
    public void setIsCompleteToTrue(Long questionSetId) {
        questionSetRepository.updateQuestionSetToTrue(questionSetId);
    }

    @Override
    public QuestionSet findQuestionSetByUserId(Long userId) {
        return questionSetRepository.findByUserId(userId);
    }

    @Override
    public List<Question> findAll() {
        return questionRepository.findAll();
    }

    @Override
    public List<QuestionSet> findAllQuestionSet() {
        return questionSetRepository.findAll();
    }

    @Override
    public void saveQuestion(Question q) {
        questionRepository.save(q);
    }

    @Override
    public QuestionSet findQuestionSetById(Long qsId) {
        return questionSetRepository.findById(qsId).orElse(null);
    }

    @Override
    public QuestionSet getQuestionSetByUserIdAndTest(Long userId, Test test) {
        return questionSetRepository.getQuestionSetByUserIdAndTest(userId, test);
    }

    @Override
    public void saveQuestionSetByHashCode(Long userId, String hashCode) {
        QuestionSet questionSet = questionSetRepository.findByHashCode(hashCode).orElse(null);
        if (questionSet == null){
            questionSet = QuestionSet.builder()
                    .hashCode(hashCode)
                    .createdBy(userService.findByUserId(userId.toString()))
                    .createdAt(LocalDateTime.now())
                    .build();

        } else {
            questionSet.setHashCode(hashCode);
            questionSet.setCreatedBy(userService.findByUserId(userId.toString()));
        }

        questionSetRepository.save(questionSet);
    }


}
