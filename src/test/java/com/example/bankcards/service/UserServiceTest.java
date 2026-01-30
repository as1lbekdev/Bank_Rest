package com.example.bankcards.service;


import com.example.bankcards.dto.UserDTO;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.ResourceNotFoundException;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private Set<Role> userRoles;

    @BeforeEach
    void setUp() {
        userRoles = new HashSet<>();
        userRoles.add(Role.USER);

        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("+998901234567")
                .roles(userRoles)
                .enabled(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .build();
    }

    @Test
    void getUserById_Success() {
        // Given
        when(userRepository.findByIdWithRoles(anyLong())).thenReturn(Optional.of(testUser));


        UserDTO result = userService.getUserById(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
        assertEquals("Test", result.getFirstName());
        assertEquals("User", result.getLastName());
        assertTrue(result.getEnabled());

        verify(userRepository, times(1)).findByIdWithRoles(1L);
    }

    @Test
    void getUserById_NotFound_ThrowsException() {

        when(userRepository.findByIdWithRoles(anyLong())).thenReturn(Optional.empty());


        assertThrows(ResourceNotFoundException.class, () -> {
            userService.getUserById(999L);
        });

        verify(userRepository, times(1)).findByIdWithRoles(999L);
    }

    @Test
    void getUserByUsername_Success() {

        when(userRepository.findByUsernameWithRoles("testuser")).thenReturn(Optional.of(testUser));


        UserDTO result = userService.getUserByUsername("testuser");


        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());

        verify(userRepository, times(1)).findByUsernameWithRoles("testuser");
    }

    @Test
    void getUserByUsername_NotFound_ThrowsException() {

        when(userRepository.findByUsernameWithRoles("nonexistent")).thenReturn(Optional.empty());


        assertThrows(ResourceNotFoundException.class, () -> {
            userService.getUserByUsername("nonexistent");
        });

        verify(userRepository, times(1)).findByUsernameWithRoles("nonexistent");
    }

    @Test
    void getAllUsers_Success() {

        User user2 = User.builder()
                .id(2L)
                .username("user2")
                .email("user2@example.com")
                .roles(userRoles)
                .build();

        Page<User> userPage = new PageImpl<>(Arrays.asList(testUser, user2));
        Pageable pageable = PageRequest.of(0, 10);

        when(userRepository.findAll(pageable)).thenReturn(userPage);

        // When
        Page<UserDTO> result = userService.getAllUsers(pageable);

        // Then
        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        assertEquals("testuser", result.getContent().get(0).getUsername());
        assertEquals("user2", result.getContent().get(1).getUsername());

        verify(userRepository, times(1)).findAll(pageable);
    }

    @Test
    void enableUser_Success() {
        // Given
        testUser.setEnabled(false);
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        // When
        UserDTO result = userService.enableUser(1L);

        // Then
        assertNotNull(result);
        assertTrue(result.getEnabled());

        verify(userRepository, times(1)).findById(1L);
        verify(userRepository, times(1)).save(testUser);
    }

    @Test
    void disableUser_Success() {
        // Given
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        // When
        UserDTO result = userService.disableUser(1L);

        // Then
        assertNotNull(result);
        assertFalse(result.getEnabled());

        verify(userRepository, times(1)).findById(1L);
        verify(userRepository, times(1)).save(testUser);
    }

    @Test
    void deleteUser_Success() {
        // Given
        when(userRepository.existsById(anyLong())).thenReturn(true);
        doNothing().when(userRepository).deleteById(anyLong());

        // When
        userService.deleteUser(1L);

        // Then
        verify(userRepository, times(1)).existsById(1L);
        verify(userRepository, times(1)).deleteById(1L);
    }

    @Test
    void deleteUser_NotFound_ThrowsException() {
        // Given
        when(userRepository.existsById(anyLong())).thenReturn(false);

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> {
            userService.deleteUser(999L);
        });

        verify(userRepository, times(1)).existsById(999L);
        verify(userRepository, never()).deleteById(anyLong());
    }

    @Test
    void loadUserByUsername_Success() {
        // Given
        when(userRepository.findByUsernameWithRoles("testuser")).thenReturn(Optional.of(testUser));

        // When
        var userDetails = userService.loadUserByUsername("testuser");

        // Then
        assertNotNull(userDetails);
        assertEquals("testuser", userDetails.getUsername());
        assertTrue(userDetails.isEnabled());
        assertTrue(userDetails.isAccountNonExpired());
        assertTrue(userDetails.isAccountNonLocked());
        assertTrue(userDetails.isCredentialsNonExpired());

        verify(userRepository, times(1)).findByUsernameWithRoles("testuser");
    }

    @Test
    void loadUserByUsername_NotFound_ThrowsException() {
        // Given
        when(userRepository.findByUsernameWithRoles("nonexistent")).thenReturn(Optional.empty());

        // When & Then
        assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class, () -> {
            userService.loadUserByUsername("nonexistent");
        });

        verify(userRepository, times(1)).findByUsernameWithRoles("nonexistent");
    }

    @Test
    void getUserById_ChecksAllFields() {
        // Given
        testUser.setPhoneNumber("+998901234567");
        when(userRepository.findByIdWithRoles(anyLong())).thenReturn(Optional.of(testUser));

        // When
        UserDTO result = userService.getUserById(1L);

        // Then
        assertEquals("+998901234567", result.getPhoneNumber());
        assertEquals("Test", result.getFirstName());
        assertEquals("User", result.getLastName());
        assertNotNull(result.getRoles());
        assertTrue(result.getRoles().contains(Role.USER));
    }
}