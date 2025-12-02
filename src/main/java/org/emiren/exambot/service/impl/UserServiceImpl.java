package org.emiren.exambot.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.emiren.exambot.dto.UserDTO;
import org.emiren.exambot.mapper.UserMapper;
import org.emiren.exambot.model.User;
import org.emiren.exambot.repository.UserRepository;
import org.emiren.exambot.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@Transactional
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository ) {
        this.userRepository = userRepository;
    }
    


    @Override
    public UserDTO findByUserId(Long userId) {
        return userRepository.findUserByUserId(userId).map(UserMapper::toUserDTO).orElse(null);
    }

    @Override
    public User findByUserId(String userId) {
        return userRepository.findUserByUserId(Long.valueOf(userId)).orElse(null);
    }


    @Override
    public User saveUser(User user) {
        try {
            log.info("Saving user with id {}", user.getUserId());
            return userRepository.save(user);
        } catch (Exception e){
            log.error("Failed to save user: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public List<User> findAllNonAdmin() {
        return userRepository.findAllNonAdmin();
    }
}
