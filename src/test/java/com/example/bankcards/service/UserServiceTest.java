package com.example.bankcards.service;

import com.example.bankcards.dto.UserCreateDTO;
import com.example.bankcards.dto.UserResponseDTO;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.BadRequestException;
import com.example.bankcards.exception.ConflictException;
import com.example.bankcards.exception.NotFoundException;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private UUID userId;
    private User user;
    private UserCreateDTO userCreateDTO;
    private UserCreateDTO userUpdateDTO;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

        user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("encodedPassword");
        user.setRole(Role.ROLE_USER);
        user.setCreatedAt(LocalDateTime.now());

        userCreateDTO = new UserCreateDTO();
        userCreateDTO.setUsername("testuser");
        userCreateDTO.setEmail("test@example.com");
        userCreateDTO.setPassword("password123");
        userCreateDTO.setRole(Role.ROLE_USER);

        userUpdateDTO = new UserCreateDTO();
        userUpdateDTO.setUsername("updateduser");
        userUpdateDTO.setEmail("updated@example.com");
        userUpdateDTO.setPassword("newpassword123");
        userUpdateDTO.setRole(Role.ROLE_ADMIN);
    }

    @Test
    void createUser_ShouldCreateNewUser() {
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.createUser(userCreateDTO);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getRole()).isEqualTo(Role.ROLE_USER);

        verify(userRepository).existsByUsername("testuser");
        verify(userRepository).existsByEmail("test@example.com");
        verify(passwordEncoder).encode("password123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_WithNullUsername_ShouldThrowBadRequestException() {
        userCreateDTO.setUsername(null);

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Username is required");

        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WithEmptyUsername_ShouldThrowBadRequestException() {
        userCreateDTO.setUsername("   ");

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Username is required");

        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WithNullEmail_ShouldThrowBadRequestException() {
        userCreateDTO.setEmail(null);

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Email is required");

        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WithEmptyEmail_ShouldThrowBadRequestException() {
        userCreateDTO.setEmail("   ");

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Email is required");

        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WithNullPassword_ShouldThrowBadRequestException() {
        userCreateDTO.setPassword(null);

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Password must be at least 6 characters");

        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WithShortPassword_ShouldThrowBadRequestException() {
        userCreateDTO.setPassword("12345");

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Password must be at least 6 characters");

        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WhenUsernameExists_ShouldThrowConflictException() {
        when(userRepository.existsByUsername(anyString())).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Username already exists");

        verify(userRepository).existsByUsername("testuser");
        verify(userRepository, never()).existsByEmail(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WhenEmailExists_ShouldThrowConflictException() {
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(userCreateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email already exists");

        verify(userRepository).existsByUsername("testuser");
        verify(userRepository).existsByEmail("test@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_WithNullRole_ShouldSetDefaultRoleUser() {
        userCreateDTO.setRole(null);

        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.createUser(userCreateDTO);

        assertThat(result).isNotNull();
        verify(userRepository).save(argThat(savedUser ->
                savedUser.getRole() == Role.ROLE_USER
        ));
    }

    @Test
    void getUserById_ShouldReturnUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserResponseDTO result = userService.getUserById(userId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getEmail()).isEqualTo("test@example.com");

        verify(userRepository).findById(userId);
    }

    @Test
    void getUserById_WithNullId_ShouldThrowBadRequestException() {
        assertThatThrownBy(() -> userService.getUserById(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("User ID cannot be null");

        verify(userRepository, never()).findById(any());
    }

    @Test
    void getUserById_WhenUserNotFound_ShouldThrowNotFoundException() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");

        verify(userRepository).findById(userId);
    }

    @Test
    void getUserByUsername_ShouldReturnUser() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        UserResponseDTO result = userService.getUserByUsername("testuser");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getUsername()).isEqualTo("testuser");

        verify(userRepository).findByUsername("testuser");
    }

    @Test
    void getUserByUsername_WithNullUsername_ShouldThrowBadRequestException() {
        assertThatThrownBy(() -> userService.getUserByUsername(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Username cannot be empty");

        verify(userRepository, never()).findByUsername(anyString());
    }

    @Test
    void getUserByUsername_WithEmptyUsername_ShouldThrowBadRequestException() {
        assertThatThrownBy(() -> userService.getUserByUsername("   "))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Username cannot be empty");

        verify(userRepository, never()).findByUsername(anyString());
    }

    @Test
    void getUserByUsername_WhenUserNotFound_ShouldThrowNotFoundException() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserByUsername("testuser"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");

        verify(userRepository).findByUsername("testuser");
    }

    @Test
    void getAllUsers_ShouldReturnListOfUsers() {
        List<User> users = List.of(user);
        when(userRepository.findAll()).thenReturn(users);

        List<UserResponseDTO> result = userService.getAllUsers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(userId);
        assertThat(result.get(0).getUsername()).isEqualTo("testuser");

        verify(userRepository).findAll();
    }

    @Test
    void getAllUsers_WhenNoUsers_ShouldReturnEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<UserResponseDTO> result = userService.getAllUsers();

        assertThat(result).isEmpty();
        verify(userRepository).findAll();
    }

    @Test
    void updateUser_ShouldUpdateUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(false);
        when(passwordEncoder.encode("newpassword123")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        assertThat(user.getUsername()).isEqualTo("updateduser");
        assertThat(user.getEmail()).isEqualTo("updated@example.com");
        assertThat(user.getPassword()).isEqualTo("newEncodedPassword");
        assertThat(user.getRole()).isEqualTo(Role.ROLE_ADMIN);

        verify(userRepository).findById(userId);
        verify(userRepository).existsByUsername("updateduser");
        verify(userRepository).existsByEmail("updated@example.com");
        verify(passwordEncoder).encode("newpassword123");
        verify(userRepository).save(user);
    }

    @Test
    void updateUser_WithNullId_ShouldThrowBadRequestException() {
        assertThatThrownBy(() -> userService.updateUser(null, userUpdateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("User ID cannot be null");

        verify(userRepository, never()).findById(any());
    }

    @Test
    void updateUser_WhenUserNotFound_ShouldThrowNotFoundException() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser(userId, userUpdateDTO))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");

        verify(userRepository).findById(userId);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_WithSameUsername_ShouldNotCheckExistence() {
        userUpdateDTO.setUsername("testuser");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(false);
        when(passwordEncoder.encode("newpassword123")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        verify(userRepository, never()).existsByUsername(anyString());
        verify(userRepository).existsByEmail("updated@example.com");
    }

    @Test
    void updateUser_WithSameEmail_ShouldNotCheckExistence() {
        userUpdateDTO.setEmail("test@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(passwordEncoder.encode("newpassword123")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        verify(userRepository).existsByUsername("updateduser");
        verify(userRepository, never()).existsByEmail(anyString());
    }

    @Test
    void updateUser_WhenUsernameExists_ShouldThrowConflictException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUser(userId, userUpdateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Username already exists");

        verify(userRepository).findById(userId);
        verify(userRepository).existsByUsername("updateduser");
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_WhenEmailExists_ShouldThrowConflictException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUser(userId, userUpdateDTO))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email already exists");

        verify(userRepository).findById(userId);
        verify(userRepository).existsByUsername("updateduser");
        verify(userRepository).existsByEmail("updated@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_WithShortPassword_ShouldThrowBadRequestException() {
        userUpdateDTO.setPassword("12345");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.updateUser(userId, userUpdateDTO))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Password must be at least 6 characters");

        verify(userRepository).findById(userId);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_WithNullUsername_ShouldNotUpdateUsername() {
        userUpdateDTO.setUsername(null);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(false);
        when(passwordEncoder.encode("newpassword123")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        assertThat(user.getUsername()).isEqualTo("testuser");
        verify(userRepository, never()).existsByUsername(anyString());
    }

    @Test
    void updateUser_WithNullEmail_ShouldNotUpdateEmail() {
        userUpdateDTO.setEmail(null);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(passwordEncoder.encode("newpassword123")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        assertThat(user.getEmail()).isEqualTo("test@example.com");
        verify(userRepository, never()).existsByEmail(anyString());
    }

    @Test
    void updateUser_WithNullPassword_ShouldNotUpdatePassword() {
        userUpdateDTO.setPassword(null);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void updateUser_WithNullRole_ShouldNotUpdateRole() {
        userUpdateDTO.setRole(null);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(false);
        when(passwordEncoder.encode("newpassword123")).thenReturn("newEncodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.updateUser(userId, userUpdateDTO);

        assertThat(result).isNotNull();
        assertThat(user.getRole()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    void deleteUser_ShouldDeleteUser() {
        when(userRepository.existsById(userId)).thenReturn(true);
        doNothing().when(userRepository).deleteById(userId);

        userService.deleteUser(userId);

        verify(userRepository).existsById(userId);
        verify(userRepository).deleteById(userId);
    }

    @Test
    void deleteUser_WithNullId_ShouldThrowBadRequestException() {
        assertThatThrownBy(() -> userService.deleteUser(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("User ID cannot be null");

        verify(userRepository, never()).existsById(any());
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void deleteUser_WhenUserNotFound_ShouldThrowNotFoundException() {
        when(userRepository.existsById(userId)).thenReturn(false);

        assertThatThrownBy(() -> userService.deleteUser(userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");

        verify(userRepository).existsById(userId);
        verify(userRepository, never()).deleteById(any());
    }
}