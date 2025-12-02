package org.emiren.exambot.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "question_sets", indexes = @Index(name = "idx_question_sets_hash_code", columnList = "hash_code", unique = true))
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QuestionSet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 12, unique = true, nullable = false)
    private String hashCode; // Студенческий билет +- // TODO студ + Вместо варианта ответа строка.

    private String name;
    @ManyToOne
    @JoinColumn(name = "created_by")
    private User createdBy;

    private LocalDateTime createdAt;
    @Builder.Default
    private Boolean isCompleted = false;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "question_set_questions",
            joinColumns = @JoinColumn(name = "question_set_id"),
            inverseJoinColumns = @JoinColumn(name = "question_id")
    )
    private List<Question> questions = new ArrayList<>();


}
