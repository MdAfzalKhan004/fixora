package com.fixora.fixora.service;

import com.fixora.fixora.dto.request.ChangePasswordRequest;
import com.fixora.fixora.dto.request.LoginRequest;
import com.fixora.fixora.dto.request.RegisterRequest;
import com.fixora.fixora.dto.response.ApiMessageResponse;
import com.fixora.fixora.dto.response.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {

    UserResponse registerCitizen(RegisterRequest request);

    UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    ApiMessageResponse logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    UserResponse getCurrentUser(Long userId);

    ApiMessageResponse changePassword(Long userId, ChangePasswordRequest request);
}
