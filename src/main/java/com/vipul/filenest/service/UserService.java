package com.vipul.filenest.service;

import com.vipul.filenest.dto.RegisterRequest;
import com.vipul.filenest.dto.UserResponse;
import com.vipul.filenest.entity.User;

public interface UserService {
    UserResponse register(RegisterRequest request);
    UserResponse getProfile(Long userId);
    User getCurrentUser(Long userId);
}
