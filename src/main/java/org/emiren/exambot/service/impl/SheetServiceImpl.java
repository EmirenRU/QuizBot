package org.emiren.exambot.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.emiren.exambot.model.*;
import org.emiren.exambot.service.QuestionService;
import org.emiren.exambot.service.SheetService;
import org.emiren.exambot.service.SubmissionService;
import org.emiren.exambot.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Slf4j
public class SheetServiceImpl implements SheetService {
    private final UserService userService;
    private final QuestionService questionService;
    private final SubmissionService submissionService;

    @Autowired
    public SheetServiceImpl(UserService userService, QuestionService questionService, SubmissionService submissionService) {
        this.userService = userService;
        this.questionService = questionService;
        this.submissionService = submissionService;
    }

    @Override
    public void readFile(XSSFWorkbook workbook, Test test) {
        Sheet sheet = workbook.getSheetAt(0);
        DataFormatter formatter = new DataFormatter();
        for (int i = 0; i < sheet.getPhysicalNumberOfRows(); i++) {
            Row row = sheet.getRow(i);
            String question = formatter.formatCellValue(row.getCell(0));
            double time = row.getCell(1).getNumericCellValue();
            Question q = new Question();
            q.setQuestionText(question);
            q.setTest(test);
            q.setTimeForDecision(time);
            questionService.saveQuestion(q);
        }

    }

    @Override
    @Transactional(readOnly = true)
    public Workbook generateReport() {
        List<Question> questions = questionService.findAll();
        List<QuestionSet> questionSets = questionService.findAllQuestionSet();
        List<Submission> submissions = submissionService.findAll();

        log.info(submissions.size() + " submissions found, " + questionSets.size() + " questionSets found");

        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("Report");

        Map<Long, Integer> questionColumnMap = new HashMap<>();
        int baseCol = 3;
        for (Question q : questions) {
            questionColumnMap.put(q.getQuestionId(), baseCol);
            baseCol += 2;
        }

        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Фамилия и имя");
        header.createCell(1).setCellValue("Студ.билет");
        header.createCell(2).setCellValue("Время начала экзамена");
        for (Question q : questions) {
            int c = questionColumnMap.get(q.getQuestionId());
            header.createCell(c).setCellValue(q.getQuestionText());
            header.createCell(c + 1).setCellValue("Потраченное время");
        }

        Map<Long, Map<Long, List<Submission>>> subsBySetThenQuestion = new HashMap<>();
        for (Submission s : submissions) {
            if (s.getQuestionSet() == null || s.getQuestion() == null || s.getUser() == null) continue;
            long qsId = s.getQuestionSet().getId();
            long qId = s.getQuestion().getQuestionId();

            subsBySetThenQuestion
                    .computeIfAbsent(qsId, k -> new HashMap<>())
                    .computeIfAbsent(qId, k -> new ArrayList<>())
                    .add(s);
        }

        subsBySetThenQuestion.forEach((qsid, m) -> {
            int submissionsCount = m.values().stream().mapToInt(List::size).sum();
            log.info("QuestionSet " + qsid + " -> " + submissionsCount + " submissions across " + m.size() + " questions");
        });

        int rowIndex = 1;
        for (QuestionSet qs : questionSets) {
            if (qs.getCreatedBy() == null) continue;
            User user = qs.getCreatedBy();

            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(user.getLastName() + " " + user.getFirstName());
            row.createCell(1).setCellValue(qs.getHashCode());
            row.createCell(2).setCellValue(qs.getCreatedAt() != null ? qs.getCreatedAt().toString() : "");

            Map<Long, List<Submission>> qToSubs = subsBySetThenQuestion.getOrDefault(qs.getId(), new HashMap<>());

            for (Question q : questions) {
                Integer qBase = questionColumnMap.get(q.getQuestionId());
                if (qBase == null) continue;

                List<Submission> list = qToSubs.get(q.getQuestionId());

                if (list == null || list.isEmpty()) {
                    row.createCell(qBase).setCellValue("");
                    row.createCell(qBase + 1).setCellValue("");
                } else {
                    list.sort((a, b) -> {
                        if (a.getSubmittedAt() == null || b.getSubmittedAt() == null) return 0;
                        return a.getSubmittedAt().compareTo(b.getSubmittedAt());
                    });

                    Submission first = list.get(0);
                    Submission last = list.get(list.size() - 1);

                    String answerDisplay = first.getSelectedText() == null ? "" : first.getSelectedText();
                    if (last != null && !Objects.equals(first.getSelectedText(), last.getSelectedText())) {
                        answerDisplay = answerDisplay + "  →  " + (last.getSelectedText() == null ? "" : last.getSelectedText());
                    }
                    row.createCell(qBase).setCellValue(answerDisplay);

                    String timeDisplay = "";
                    if (first.getDecisionTime() != null) {
                        timeDisplay = (first.getDecisionTime() / 60) + " мин";
                    }
                    if (last != null && last.getDecisionTime() != null && !Objects.equals(first.getDecisionTime(), last.getDecisionTime())) {
                        timeDisplay = timeDisplay + "  →  " + (last.getDecisionTime() / 60) + " мин";
                    }
                    if (q.getTimeForDecision() != null) {
                        timeDisplay = timeDisplay + " / " + (q.getTimeForDecision() / 60) + " мин";
                    }
                    row.createCell(qBase + 1).setCellValue(timeDisplay);
                }
            }
        }

        return wb;
    }

}
