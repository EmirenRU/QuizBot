package org.emiren.exambot.dto;


import lombok.Getter;
import lombok.Setter;

import java.util.List;
@Getter
@Setter
public class ActiveSession {
    private final Long questionSetId;

    private final List<Long> questionIds;
    private int index = 0;
    private long questionStartTimeStamp;

    public  ActiveSession(Long questionSetId, List<Long> questionIds) {
        this.questionSetId = questionSetId;
        this.questionIds = questionIds;
    }

    public Long currentQuestionId() { return questionIds.get(index); }
    public boolean hasNext() { return index < questionIds.size() - 1; }
    public void advance() { index++; }
    public int size() { return questionIds.size(); }
}
