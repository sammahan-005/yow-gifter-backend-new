package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.AuthResponse;
import com.yowyob.demo.adapter.in.web.dto.LoginRequest;
import com.yowyob.demo.adapter.in.web.dto.RegisterRequest;
import com.yowyob.demo.adapter.in.web.dto.UserDto;
import com.yowyob.demo.adapter.in.web.dto.UserPublicDto;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.security.GoogleTokenVerifier;
import com.yowyob.demo.security.JwtService;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserJpaRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final GoogleTokenVerifier googleTokenVerifier;

    public AuthService(
            UserJpaRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            GoogleTokenVerifier googleTokenVerifier
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.googleTokenVerifier = googleTokenVerifier;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String trimmedUsername = request.username().trim();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un compte existe déjà avec cette adresse email.");
        }
        if (userRepository.existsByUsername(trimmedUsername)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce pseudonyme est déjà utilisé.");
        }

        String finalFirstName = (request.firstName() != null && !request.firstName().trim().isEmpty())
                ? request.firstName().trim()
                : trimmedUsername;
        String finalLastName = request.lastName() != null ? request.lastName().trim() : "";

        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setUsername(trimmedUsername);
        user.setFirstName(finalFirstName);
        user.setLastName(finalLastName);
        user.setPhone(request.phone());
        user.setCity(request.city() != null ? request.city() : "Yaoundé");
        user.setNeighborhood(request.neighborhood());
        user.setAge(request.age());
        user.setBio(request.bio());
        user.setVerified(false);

        user = userRepository.save(user);
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(userDetails);

        return new AuthResponse(token, DtoMapper.toUserDto(user));
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.email().trim();

        userRepository.findByEmail(identifier.toLowerCase(Locale.ROOT))
                .or(() -> userRepository.findByUsername(identifier))
                .ifPresent(existing -> {
                    if (existing.getPasswordHash() == null || existing.getPasswordHash().isBlank()) {
                        throw new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Ce compte utilise la connexion Google. Veuillez vous connecter avec Google."
                        );
                    }
                });

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(identifier, request.password())
            );
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants incorrects.");
        }

        UserEntity user = userRepository.findByEmail(identifier.toLowerCase(Locale.ROOT))
                .or(() -> userRepository.findByUsername(identifier))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(userDetails);

        return new AuthResponse(token, DtoMapper.toUserDto(user));
    }

    @Transactional
    public AuthResponse loginWithGoogle(String idToken) {
        GoogleTokenVerifier.GoogleUserInfo googleUser = googleTokenVerifier.verify(idToken);
        String normalizedEmail = googleUser.email().trim().toLowerCase(Locale.ROOT);

        UserEntity user = userRepository.findByGoogleId(googleUser.sub())
                .or(() -> userRepository.findByEmail(normalizedEmail))
                .map(existing -> linkExistingGoogleUser(existing, googleUser))
                .orElseGet(() -> createGoogleUser(normalizedEmail, googleUser));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(userDetails);

        return new AuthResponse(token, DtoMapper.toUserDto(user));
    }

    private UserEntity linkExistingGoogleUser(UserEntity existing, GoogleTokenVerifier.GoogleUserInfo googleUser) {
        boolean changed = false;
        if (existing.getGoogleId() == null) {
            existing.setGoogleId(googleUser.sub());
            changed = true;
        }
        if (!existing.isVerified()) {
            existing.setVerified(true);
            changed = true;
        }
        if ((existing.getAvatarUrl() == null || existing.getAvatarUrl().isBlank())
                && googleUser.picture() != null && !googleUser.picture().isBlank()) {
            existing.setAvatarUrl(googleUser.picture());
            changed = true;
        }
        if ((existing.getFirstName() == null || existing.getFirstName().isBlank())
                && googleUser.givenName() != null && !googleUser.givenName().isBlank()) {
            existing.setFirstName(googleUser.givenName().trim());
            changed = true;
        }
        if ((existing.getLastName() == null || existing.getLastName().isBlank())
                && googleUser.familyName() != null && !googleUser.familyName().isBlank()) {
            existing.setLastName(googleUser.familyName().trim());
            changed = true;
        }
        return changed ? userRepository.save(existing) : existing;
    }

    private UserEntity createGoogleUser(String normalizedEmail, GoogleTokenVerifier.GoogleUserInfo googleUser) {
        String username = generateUniqueUsername(normalizedEmail, googleUser.givenName());
        String firstName = (googleUser.givenName() != null && !googleUser.givenName().isBlank())
                ? googleUser.givenName().trim()
                : username;
        String lastName = googleUser.familyName() != null ? googleUser.familyName().trim() : "";

        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setGoogleId(googleUser.sub());
        user.setAuthProvider("GOOGLE");
        user.setPasswordHash(null);
        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setCity("Yaoundé");
        user.setNeighborhood("Melen");
        if (googleUser.picture() != null && !googleUser.picture().isBlank()) {
            user.setAvatarUrl(googleUser.picture());
        }
        user.setVerified(true);

        return userRepository.save(user);
    }

    private String generateUniqueUsername(String email, String givenName) {
        String baseSource = (givenName != null && !givenName.isBlank())
                ? givenName
                : email.substring(0, email.indexOf('@'));
        String base = baseSource.replaceAll("[^a-zA-Z0-9_-]", "").toLowerCase(Locale.ROOT);
        if (base.length() < 3) {
            base = "gifter";
        }
        if (base.length() > 24) {
            base = base.substring(0, 24);
        }

        String candidate = base;
        while (userRepository.existsByUsername(candidate)) {
            int suffix = ThreadLocalRandom.current().nextInt(1000, 9999);
            candidate = base + "_" + suffix;
        }
        return candidate;
    }

    public UserDto getCurrentUser(String email) {
        UserEntity user = findByEmailOrThrow(email);
        return DtoMapper.toUserDto(user);
    }

    @Transactional
    public UserDto updateProfile(String email, UserDto updateDto) {
        UserEntity user = findByEmailOrThrow(email);

        if (updateDto.username() != null && !updateDto.username().trim().isEmpty()) {
            String newUsername = updateDto.username().trim();
            if (!newUsername.equals(user.getUsername())) {
                if (userRepository.existsByUsername(newUsername)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce nom d'utilisateur est déjà utilisé.");
                }
                user.setUsername(newUsername);
            }
        }

        if (updateDto.firstName() != null) user.setFirstName(updateDto.firstName().trim());
        if (updateDto.lastName() != null) user.setLastName(updateDto.lastName().trim());
        if (updateDto.neighborhood() != null) user.setNeighborhood(updateDto.neighborhood().trim());
        if (updateDto.age() != null) user.setAge(updateDto.age());
        if (updateDto.bio() != null) user.setBio(updateDto.bio().trim());

        user = userRepository.save(user);
        return DtoMapper.toUserDto(user);
    }

    @Transactional
    public UserDto uploadAvatar(String email, MultipartFile file) {
        UserEntity user = findByEmailOrThrow(email);

        if (file.getSize() > 2 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'image de profil est trop lourde (max 2 Mo).");
        }

        String contentType = file.getContentType();
        if (contentType == null
                || (!contentType.equals("image/jpeg")
                && !contentType.equals("image/png")
                && !contentType.equals("image/webp"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Format non supporté. Utilisez JPG, PNG ou WEBP.");
        }

        try (InputStream is = file.getInputStream()) {
            if (ImageIO.read(is) == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier fourni n'est pas une image valide.");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier.");
        }

        try {
            user.setAvatarData(file.getBytes());
            user.setAvatarContentType(contentType);
            user.setAvatarUrl("/api/v1/users/" + user.getId() + "/avatar");
            user = userRepository.save(user);
            return DtoMapper.toUserDto(user);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur lors de la sauvegarde de l'image.");
        }
    }

    public UserPublicDto getPublicUser(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil citoyen introuvable."));
        return DtoMapper.toUserPublicDto(user);
    }

    public UserEntity findByIdOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private UserEntity findByEmailOrThrow(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }
}

