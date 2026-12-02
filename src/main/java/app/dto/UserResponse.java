package app.dto;

import app.model.User;
import java.util.List;

public record UserResponse(Long id, String username, String fullName, boolean enabled, boolean demo, List<String> roles) {
    public static UserResponse of(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.isEnabled(), u.isDemo(),
                u.getRoles().stream().map(r -> r.getName()).sorted().toList());
    }
}
