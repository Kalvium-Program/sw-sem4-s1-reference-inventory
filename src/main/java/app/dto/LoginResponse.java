package app.dto;

import java.util.List;

public record LoginResponse(String token, String tokenType, long expiresInSeconds,
                            String username, String fullName, List<String> roles) {}
