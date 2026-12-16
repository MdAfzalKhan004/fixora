package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.request.ChangePasswordRequest;
import com.fixora.fixora.dto.request.LoginRequest;
import com.fixora.fixora.dto.request.RegisterRequest;
import com.fixora.fixora.dto.response.ApiMessageResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.ConflictException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.security.CustomUserDetails;
import com.fixora.fixora.service.AuthService;
import com.fixora.fixora.util.DtoMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @Override
    @Transactional
    public UserResponse registerCitizen(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email address already exists.");
        }

        User citizen = new User();
        citizen.setFullName(request.fullName().trim());
        citizen.setEmail(normalizedEmail);
        citizen.setPhone(request.phone().trim());
        citizen.setPasswordHash(passwordEncoder.encode(request.password()));
        citizen.setRole(UserRole.CITIZEN);
        citizen.setActive(true);
        citizen.setMustChangePassword(false);

        User saved = userRepository.save(citizen);
        return DtoMapper.toUserResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse login(
            LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        UsernamePasswordAuthenticationToken token = UsernamePasswordAuthenticationToken.unauthenticated(
                normalizedEmail, request.password());

        Authentication authentication = authenticationManager.authenticate(token);
        SecurityContext context = securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(authentication);
        securityContextHolderStrategy.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        User user = userRepository.findByIdWithDepartment(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return DtoMapper.toUserResponse(user);
    }

    @Override
    public ApiMessageResponse logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        securityContextHolderStrategy.clearContext();

        Cookie cookie = new Cookie("FIXORA_SESSION", "");
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        httpResponse.addCookie(cookie);

        return new ApiMessageResponse(true, "Logged out successfully.");
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findByIdWithDepartment(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return DtoMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public ApiMessageResponse changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
        return new ApiMessageResponse(true, "Password updated successfully.");
    }
}
