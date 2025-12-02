package org.emiren.exambot.service;

import org.emiren.exambot.dto.UserDTO;
import org.emiren.exambot.model.User;

import java.util.List;

public interface UserService {
    UserDTO findByUserId(Long userId);
    User findByUserId(String userId);
    User saveUser(User user);

    List<User> findAllNonAdmin();
}
