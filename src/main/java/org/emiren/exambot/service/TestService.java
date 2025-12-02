package org.emiren.exambot.service;

import org.emiren.exambot.model.Test;

import java.util.Collection;
import java.util.List;

public interface TestService {
    Test saveTest(Test test);

    List<Test> findAllTests();
}
