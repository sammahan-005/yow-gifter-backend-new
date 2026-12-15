package com.yowyob.demo.application.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.yowyob.demo.adapter.in.web.dto.AuthResponse;
import com.yowyob.demo.adapter.in.web.dto.LoginRequest;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.security.GoogleIdTokenVerifierImpl;
import com.yowyob.demo.security.GoogleTokenVerifier;
import com.yowyob.demo.security.JwtService;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceGoogleTest {

    @Mock
    private UserJpaRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private GoogleTokenVerifier googleTokenVerifier;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginWithGoogle_createsNewUserWhenNotFound() {
        var googleInfo = new GoogleTokenVerifier.GoogleUserInfo(
                "google-sub-123",
                "Alice@Example.com",
                true,
                "Alice",
                "Mbarga",
                "https://lh3.googleusercontent.com/avatar.png"
        );
        when(googleTokenVerifier.verify("valid-token")).thenReturn(googleInfo);
        when(userRepository.findByGoogleId("google-sub-123")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity entity = inv.getArgument(0);
            entity.setId(42L);
            return entity;
        });

        UserDetails userDetails = new User("alice@example.com", "", Collections.emptyList());
        when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(userDetails);
        when(jwtService.generateToken(userDetails)).thenReturn("jwt-token-xyz");

        AuthResponse response = authService.loginWithGoogle("valid-token");

        assertEquals("jwt-token-xyz", response.token());
        assertEquals("alice@example.com", response.user().email());
        assertEquals("alice", response.user().username());
        assertTrue(response.user().isVerified());

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertNull(captor.getValue().getPasswordHash());
        assertEquals("GOOGLE", captor.getValue().getAuthProvider());
        assertEquals("google-sub-123", captor.getValue().getGoogleId());
    }

    @Test
    void loginWithGoogle_linksExistingAccountByEmail() {
        UserEntity existing = new UserEntity();
        existing.setId(7L);
        existing.setEmail("bob@yowgifter.cm");
        existing.setUsername("bob_cm");
        existing.setFirstName("Bob");
        existing.setLastName("Ndi");
        existing.setCity("Yaoundé");
        existing.setNeighborhood("Bastos");
        existing.setVerified(false);

        var googleInfo = new GoogleTokenVerifier.GoogleUserInfo(
                "google-sub-999",
                "bob@yowgifter.cm",
                true,
                "Bob",
                "Ndi",
                "https://lh3.googleusercontent.com/bob.png"
        );
        when(googleTokenVerifier.verify("valid-token")).thenReturn(googleInfo);
        when(userRepository.findByGoogleId("google-sub-999")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("bob@yowgifter.cm")).thenReturn(Optional.of(existing));
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDetails userDetails = new User("bob@yowgifter.cm", "hashed", Collections.emptyList());
        when(userDetailsService.loadUserByUsername("bob@yowgifter.cm")).thenReturn(userDetails);
        when(jwtService.generateToken(userDetails)).thenReturn("jwt-bob");

        AuthResponse response = authService.loginWithGoogle("valid-token");

        assertEquals("jwt-bob", response.token());
        assertEquals("google-sub-999", existing.getGoogleId());
        assertTrue(existing.isVerified());
        assertEquals("https://lh3.googleusercontent.com/bob.png", existing.getAvatarUrl());
    }

    @Test
    void login_rejectsPasswordLoginForGoogleOnlyAccount() {
        UserEntity googleOnly = new UserEntity();
        googleOnly.setEmail("google@yowgifter.cm");
        googleOnly.setPasswordHash(null);

        when(userRepository.findByEmail("google@yowgifter.cm")).thenReturn(Optional.of(googleOnly));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest("google@yowgifter.cm", "Secret123"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void verifier_throwsServiceUnavailableWhenClientIdMissing() {
        GoogleIdTokenVerifierImpl verifier = new GoogleIdTokenVerifierImpl("");
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify("any-token")
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
    }
}

