package com.raheel.agenticqa.config;

/** In-memory credentials value; its generated string representation is intentionally redacted. */
public record Credentials(String username, String password) {
    public Credentials {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username is required");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("password is required");
        }
    }

    @Override
    public String toString() {
        return "Credentials[username=<redacted>, password=<redacted>]";
    }
}
