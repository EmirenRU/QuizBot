package org.emiren.exambot.mapper;

import org.emiren.exambot.dto.UserDTO;
import org.emiren.exambot.model.Submission;
import org.emiren.exambot.model.User;
import org.emiren.exambot.service.SubmissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class UserMapper {
    private static SubmissionService submissionService;

    @Autowired
    public UserMapper(SubmissionService submissionService) {
        UserMapper.submissionService = submissionService;
    }

    public static UserDTO toUserDTO(User user){
        return UserDTO.builder()
                .userId(user.getUserId())
                .id(user.getId())
                .createdAt(user.getCreatedAt())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .submissionIds(user.getSubmissions() != null
                        ? user.getSubmissions().stream()
                            .map(Submission::getSubmissionId)
                            .toList()
                        : null
                )
                .build();
    }

    public static User       toUser(UserDTO user) {
        return User.builder()
                .id(user.getId())
                .lastName(user.getLastName())
                .firstName(user.getFirstName())
                .createdAt(user.getCreatedAt())
                .submissions(submissionService.getSubmissionsBySubmissionIds(user.getSubmissionIds()))
                .build();
    }

}
