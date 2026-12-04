package br.com.isiflix.demomcp.auth;

public record TokenResponse(String accessToken, String refreshToken, 
        String tokenType, Long expiresInSeconds) {}