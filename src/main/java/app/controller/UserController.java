package app.controller;

import app.dto.RoleChangeRequest;
import app.dto.UserResponse;
import app.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users (ADMIN only)")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @Operation(summary = "List all users")
    @GetMapping
    public List<UserResponse> list() { return service.list(); }

    @Operation(summary = "Change a user's role")
    @PutMapping("/{id}/role")
    public UserResponse setRole(@PathVariable Long id, @Valid @RequestBody RoleChangeRequest r) {
        return service.setRole(id, r.role());
    }
}
