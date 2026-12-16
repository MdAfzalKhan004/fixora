package com.fixora.fixora.service;

import com.fixora.fixora.dto.request.LoginRequest;
import com.fixora.fixora.dto.request.RegisterRequest;
import com.fixora.fixora.dto.response.ApiMessageResponse;
import com.fixora.fixora.dto.response.UserResponse;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.ConflictException;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.security.CustomUserDetails;
import com.fixora.fixora.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private SecurityContextRepository securityContextRepository;

    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthServiceImpl(userRepository, passwordEncoder, authenticationManager, securityContextRepository);
        SecurityContextHolder.clearContext();
    }

    @Test
    void registersCitizenWithBcryptHashAndLowercaseEmail() {
        RegisterRequest request = new RegisterRequest(
                "Ananya Sharma", "Ananya@Example.com", "+91 9876543210", "StrongPass123!");
        when(userRepository.existsByEmailIgnoreCase("ananya@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UserResponse response = authService.registerCitizen(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals(UserRole.CITIZEN, saved.getRole());
        assertEquals("ananya@example.com", saved.getEmail());
        assertNotEquals("StrongPass123!", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("StrongPass123!", saved.getPasswordHash()));
        assertEquals(10L, response.id());
        assertEquals(UserRole.CITIZEN, response.role());
    }

    @Test
    void preventsDuplicateEmailRegistration() {
        RegisterRequest request = new RegisterRequest(
                "Ananya Sharma", "ananya@example.com", "9876543210", "StrongPass123!");
        when(userRepository.existsByEmailIgnoreCase("ananya@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.registerCitizen(request));
    }

    @Test
    void loginSavesSecurityContextAndLogoutClearsSession() {
        User user = new User();
        user.setId(5L);
        user.setFullName("Ananya Sharma");
        user.setEmail("ananya@example.com");
        user.setPasswordHash(passwordEncoder.encode("StrongPass123!"));
        user.setRole(UserRole.CITIZEN);
        user.setActive(true);

        CustomUserDetails principal = new CustomUserDetails(user);
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(user));

        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();

        UserResponse loggedIn = authService.login(new LoginRequest("ananya@example.com", "StrongPass123!"), req, res);

        assertEquals(5L, loggedIn.id());
        verify(securityContextRepository).saveContext(any(SecurityContext.class), any(), any());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());

        req.getSession(true);
        ApiMessageResponse logoutRes = authService.logout(req, res);
        assertTrue(logoutRes.success());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
