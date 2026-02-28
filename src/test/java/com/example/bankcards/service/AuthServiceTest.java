package com.example.bankcards.service;

import com.example.bankcards.dto.AuthRequestDTO;
import com.example.bankcards.dto.AuthResponseDTO;
import com.example.bankcards.dto.UserCreateDTO;
import com.example.bankcards.dto.UserResponseDTO;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.Token;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.ConflictException;
import com.example.bankcards.exception.NotFoundException;
import com.example.bankcards.exception.UnauthorizedException;
import com.example.bankcards.repository.TokenRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private UserCreateDTO userCreateDTO;
    private User user;
    private AuthRequestDTO authRequestDTO;
    private Token token;
    private UUID userId;
    private UUID tokenId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tokenId = UUID.randomUUID();

        userCreateDTO = new UserCreateDTO();
        userCreateDTO.setUsername("testuser");
        userCreateDTO.setEmail("test@example.com");
        userCreateDTO.setPassword("password123");
        userCreateDTO.setRole(Role.ROLE_USER);

        user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("encodedPassword");
        user.setRole(Role.ROLE_USER);
        user.setCreatedAt(LocalDateTime.now());

        authRequestDTO = new AuthRequestDTO();
        authRequestDTO.setEmail("test@example.com");
        authRequestDTO.setPassword("password123");

        token = Token.builder()
                .id(tokenId)
                .accessToken("test-jwt-token-123")
                .owner(user)
                .valid(true)
                .build();
    }

    @Test
    void register_ShouldCreateNewUser() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = authService.register(userCreateDTO);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getUsername()).isEqualTo(user.getUsername());
        assertThat(result.getEmail()).isEqualTo(user.getEmail());
        assertThat(result.getRole()).isEqualTo(user.getRole());

        verify(userRepository).existsByEmail(userCreateDTO.getEmail());
        verify(userRepository).existsByUsername(userCreateDTO.getUsername());
        verify(passwordEncoder).encode(userCreateDTO.getPassword());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void login_ShouldReturnAuthResponse() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtService.generateToken(any(User.class))).thenReturn("test-jwt-token-123");
        when(tokenRepository.save(any(Token.class))).thenReturn(token);

        AuthResponseDTO result = authService.login(authRequestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getToken()).isEqualTo("test-jwt-token-123");
        assertThat(result.getType()).isEqualTo("Bearer");
        assertThat(result.getEmail()).isEqualTo(user.getEmail());
        assertThat(result.getRole()).isEqualTo(user.getRole().name());

        verify(userRepository).findByEmail(authRequestDTO.getEmail());
        verify(passwordEncoder).matches(authRequestDTO.getPassword(), user.getPassword());
        verify(jwtService).generateToken(user);
        verify(tokenRepository).save(any(Token.class));
    }

    @Test
    void logout_ShouldInvalidateToken() {
        String authHeader = "Bearer test-jwt-token-123";
        String tokenValue = "test-jwt-token-123";

        when(tokenRepository.findByAccessToken(anyString())).thenReturn(Optional.of(token));

        authService.logout(authHeader);

        assertThat(token.isValid()).isFalse();
        verify(tokenRepository).findByAccessToken(tokenValue);
        verify(tokenRepository).save(token);
    }

    @Test
    void register_WithNullRole_ShouldSetDefaultRoleUser() {
        userCreateDTO.setRole(null);

        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = authService.register(userCreateDTO);

        assertThat(result).isNotNull();
        verify(userRepository).save(argThat(savedUser ->
                savedUser.getRole() == Role.ROLE_USER
        ));
    }

    @Test
    void register_WhenEmailExists_ShouldThrowConflictException() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(userCreateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email already exists");

        verify(userRepository).existsByEmail(userCreateDTO.getEmail());
        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_WhenUsernameExists_ShouldThrowConflictException() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(userCreateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Username already exists");

        verify(userRepository).existsByEmail(userCreateDTO.getEmail());
        verify(userRepository).existsByUsername(userCreateDTO.getUsername());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_WhenUserNotFound_ShouldThrowNotFoundException() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(authRequestDTO))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");

        verify(userRepository).findByEmail(authRequestDTO.getEmail());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void login_WhenPasswordInvalid_ShouldThrowUnauthorizedException() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(authRequestDTO))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid password");

        verify(userRepository).findByEmail(authRequestDTO.getEmail());
        verify(passwordEncoder).matches(authRequestDTO.getPassword(), user.getPassword());
        verify(jwtService, never()).generateToken(any());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void logout_WhenAuthHeaderIsNull_ShouldThrowUnauthorizedException() {
        assertThatThrownBy(() -> authService.logout(null))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid token format");

        verify(tokenRepository, never()).findByAccessToken(anyString());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void logout_WhenAuthHeaderDoesNotStartWithBearer_ShouldThrowUnauthorizedException() {
        String authHeader = "InvalidToken";

        assertThatThrownBy(() -> authService.logout(authHeader))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid token format");

        verify(tokenRepository, never()).findByAccessToken(anyString());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void logout_WhenTokenNotFound_ShouldThrowNotFoundException() {
        String authHeader = "Bearer test-jwt-token-123";

        when(tokenRepository.findByAccessToken(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.logout(authHeader))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Token not found");

        verify(tokenRepository).findByAccessToken(anyString());
        verify(tokenRepository, never()).save(any());
    }
}