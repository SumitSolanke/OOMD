package com.nt.cont;

import org.springframework.stereotype.Service;

@Service
public class AuthService {

    public boolean validateUser(String userId, String password) {
        // Hardcoded for simplicity. Replace with DB validation.
        return "admin".equals(userId) && "password123".equals(password);
    }
}