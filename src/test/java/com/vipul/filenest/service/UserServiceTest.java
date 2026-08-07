package com.vipul.filenest.service;

import com.vipul.filenest.dto.RegisterRequest;
import com.vipul.filenest.dto.UserResponse;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.DuplicateResourceException;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.repository.UserRepository;
import com.vipul.filenest.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService, "defaultQuota", 1000L);
    }

    @Test
    public void  register_ShouldRegisterUserSuccessfully() {
        // Arrange
        RegisterRequest request = RegisterRequest.builder()
                .username("testuser")
                .email("testuser@example.com")
                .password("testpassword")
                .build();

        User savedUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("testuser@example.com")
                .password("encodedPassword")
                .storageUsed(0)
                .storageLimit(1000L)
                .build();

        when(userRepository.existsByUsername(request.getUsername()))
                .thenReturn(false);

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        // Act
        UserResponse response = userService.register(request);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("testuser", response.getUsername());
        assertEquals("testuser@example.com", response.getEmail());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User user = captor.getValue();

        assertEquals("testuser", user.getUsername());
        assertEquals("testuser@example.com", user.getEmail());
        assertEquals("encodedPassword", user.getPassword());
        assertEquals(0, user.getStorageUsed());
        assertEquals(1000L, user.getStorageLimit());

        verify(userRepository).existsByUsername(request.getUsername());
        verify(userRepository).existsByEmail(request.getEmail());
        verify(passwordEncoder).encode(request.getPassword());
    }

    @Test
    public void register_ShouldThrowDuplicateResourceException_WhenUsernameExists() {
        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.register(RegisterRequest.builder()
                .username("testuser")
                .email("testuser@example.com")
                .password("testpassword")
                .build()));

        verify(userRepository).existsByUsername("testuser");
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    public void register_ShouldThrowDuplicateResourceException_WhenEmailExists() {
        when(userRepository.existsByUsername("testuser2")).thenReturn(false);

        when(userRepository.existsByEmail("testuser@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.register(RegisterRequest.builder()
                .username("testuser2")
                .email("testuser@example.com")
                .password("testpassword")
                .build()));

        verify(userRepository).existsByUsername("testuser2");
        verify(userRepository).existsByEmail("testuser@example.com");
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    public void getProfile_ShouldReturnProfile() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("testuser@example.com");
        user.setPassword("encodedPassword");
        user.setStorageUsed(0);
        user.setStorageLimit(1000L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getProfile(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("testuser", response.getUsername());
        assertEquals("testuser@example.com", response.getEmail());

        verify(userRepository).findById(1L);
    }

    @Test
    public void getProfile_ShouldThrowResourceNotFoundException_WhenUserDoesNotExist() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getProfile(1L));
        verify(userRepository).findById(1L);
    }

    @Test
    public void getCurrentUser_ShouldReturnUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("testuser@example.com");
        user.setPassword("encodedPassword");
        user.setStorageUsed(0);
        user.setStorageLimit(1000L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User response = userService.getCurrentUser(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("testuser", response.getUsername());
        assertEquals("testuser@example.com", response.getEmail());

        verify(userRepository).findById(1L);
    }

    @Test
    public void getCurrentUser_ShouldThrowResourceNotFoundException_WhenUserNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getCurrentUser(1L));
        verify(userRepository).findById(1L);
    }
}