package com.vipul.filenest.service.impl;

import com.vipul.filenest.dto.RegisterRequest;
import com.vipul.filenest.dto.UserResponse;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.DuplicateResourceException;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.mapper.EntityMapper;
import com.vipul.filenest.repository.UserRepository;
import com.vipul.filenest.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${storage.default-quota}")
    private long defaultQuota;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already in use");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .storageUsed(0)
                .storageLimit(defaultQuota)
                .build();

        return EntityMapper.toUserResponse(userRepository.save(user));
    }

    @Override
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return EntityMapper.toUserResponse(user);
    }

    @Override
    public User getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
