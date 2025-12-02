package org.emiren.exambot.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Builder
@Table(name = "users")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    private Long id;

    private Long userId;
    private String firstName;
    private String lastName;
    @Builder.Default
    private String role = "USER";
    private LocalDateTime createdAt;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "user", fetch =  FetchType.LAZY)
    @Builder.Default
    private List<Submission> submissions = new ArrayList<>();
}
