package com.example.bankcards.controller;

import com.example.bankcards.dto.AuthRequestDTO;
import com.example.bankcards.dto.AuthResponseDTO;
import com.example.bankcards.dto.UserCreateDTO;
import com.example.bankcards.dto.UserResponseDTO;
import com.example.bankcards.entity.Role;
import com.example.bankcards.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private ObjectMapper objectMapper;
    private UserCreateDTO userCreateDTO;
    private UserResponseDTO userResponseDTO;
    private AuthRequestDTO authRequestDTO;
    private AuthResponseDTO authResponseDTO;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
        objectMapper = new ObjectMapper();

        UUID userId = UUID.randomUUID();

        userCreateDTO = new UserCreateDTO();
        userCreateDTO.setUsername("testuser");
        userCreateDTO.setEmail("test@example.com");
        userCreateDTO.setPassword("password123");
        userCreateDTO.setRole(Role.ROLE_USER);

        userResponseDTO = new UserResponseDTO();
        userResponseDTO.setId(userId);
        userResponseDTO.setUsername("testuser");
        userResponseDTO.setEmail("test@example.com");
        userResponseDTO.setRole(Role.ROLE_USER);
        userResponseDTO.setCreatedAt(LocalDateTime.now());

        authRequestDTO = new AuthRequestDTO();
        authRequestDTO.setEmail("test@example.com");
        authRequestDTO.setPassword("password123");

        authResponseDTO = AuthResponseDTO.builder()
                .token("jwt-token-123")
                .type("Bearer")
                .email("test@example.com")
                .role("ROLE_USER")
                .build();
    }

    @Test
    void register_ShouldReturnCreatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        userResponseDTO.setId(userId);

        when(authService.register(any(UserCreateDTO.class))).thenReturn(userResponseDTO);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userCreateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value(userResponseDTO.getUsername()))
                .andExpect(jsonPath("$.email").value(userResponseDTO.getEmail()))
                .andExpect(jsonPath("$.role").value(userResponseDTO.getRole().toString()));

        verify(authService, times(1)).register(any(UserCreateDTO.class));
    }

    @Test
    void login_ShouldReturnAuthResponse() throws Exception {
        when(authService.login(any(AuthRequestDTO.class))).thenReturn(authResponseDTO);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authRequestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(authResponseDTO.getToken()))
                .andExpect(jsonPath("$.type").value(authResponseDTO.getType()))
                .andExpect(jsonPath("$.email").value(authResponseDTO.getEmail()))
                .andExpect(jsonPath("$.role").value(authResponseDTO.getRole()));

        verify(authService, times(1)).login(any(AuthRequestDTO.class));
    }

    @Test
    void logout_ShouldReturnOk() throws Exception {
        String authHeader = "Bearer jwt-token-123";
        doNothing().when(authService).logout(authHeader);

        mockMvc.perform(post("/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk());

        verify(authService, times(1)).logout(authHeader);
    }

    @Test
    void register_WithInvalidData_ShouldReturnBadRequest() throws Exception {
        UserCreateDTO invalidDto = new UserCreateDTO();
        invalidDto.setUsername("ab");
        invalidDto.setEmail("invalid-email");
        invalidDto.setPassword("123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    @Test
    void login_WithInvalidData_ShouldReturnBadRequest() throws Exception {
        AuthRequestDTO invalidDto = new AuthRequestDTO();
        invalidDto.setEmail("invalid-email");
        invalidDto.setPassword("");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    @Test
    void logout_WithoutAuthHeader_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/auth/logout"))
                .andExpect(status().isBadRequest());

        verify(authService, never()).logout(any());
    }
}