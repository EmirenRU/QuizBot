package org.emiren.exambot.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

// TODO 20x12

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "questions")
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long questionId;

    private String questionText;
    private Double timeForDecision;

    @OneToMany(mappedBy = "question",cascade =  CascadeType.ALL)
    private List<Submission> submissions = new ArrayList<>();
    @ManyToMany(mappedBy = "questions")
    private List<QuestionSet> questionSets = new ArrayList<>();

    @ManyToOne()
    @JoinColumn(name = "test_id")
    private Test test;

}
