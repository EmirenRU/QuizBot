package org.emiren.exambot.service.impl;

import org.emiren.exambot.model.Test;
import org.emiren.exambot.repository.TestRepository;
import org.emiren.exambot.service.TestService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TestServiceImpl implements TestService {
    private final TestRepository testRepository;

    public TestServiceImpl(TestRepository testRepository) {
        this.testRepository = testRepository;
    }

    @Override
    public Test saveTest(Test test) {
        return testRepository.save(test);
    }

    @Override
    public List<Test> findAllTests() {
        return testRepository.findAll();
    }
}
