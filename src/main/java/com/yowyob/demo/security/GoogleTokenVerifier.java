package com.yowyob.demo.security;

public interface GoogleTokenVerifier {

    record GoogleUserInfo(
            String sub,
            String email,
            boolean emailVerified,
            String givenName,
            String familyName,
            String picture
    ) {
    }

    GoogleUserInfo verify(String idToken);
}

