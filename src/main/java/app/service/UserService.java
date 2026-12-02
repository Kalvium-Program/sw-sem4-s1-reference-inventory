package app.service;

import app.dto.RegisterRequest;
import app.dto.UserResponse;
import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.model.Role;
import app.model.User;
import app.repository.RoleRepository;
import app.repository.UserRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAll().stream().map(UserResponse::of).toList();
    }

    /** Public sign-up always creates a STAFF user. Only an ADMIN can change roles. */
    @Transactional
    public UserResponse register(RegisterRequest r) {
        if (users.findByUsername(r.username()).isPresent()) {
            throw new ConflictException("The username '" + r.username() + "' is already taken");
        }
        User u = User.create(r.username(), encoder.encode(r.password()), r.fullName());
        u.getRoles().add(role("STAFF"));
        return UserResponse.of(users.save(u));
    }

    @Transactional
    public UserResponse setRole(Long id, String roleName) {
        User u = users.findById(id).orElseThrow(() -> new NotFoundException("User", id));
        u.getRoles().clear();
        u.getRoles().add(role(roleName));
        return UserResponse.of(u);
    }

    private Role role(String name) {
        return roles.findByName(name).orElseThrow(() -> new NotFoundException("Role", name));
    }
}
