package org.emiren.exambot.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {

    private Long id;
    private Long userId;
    private String firstName;
    private String lastName;
    private LocalDateTime createdAt;
    private String role;
    private List<Long> submissionIds;
}
