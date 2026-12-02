package app.controller;

import app.service.DemoDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin")
public class AdminController {
    private final DemoDataService demo;

    public AdminController(DemoDataService demo) { this.demo = demo; }

    @Operation(summary = "Reset the shared demo data to its starting state (ADMIN). Everyone's changes are removed")
    @PostMapping("/reset-demo")
    public Map<String, String> reset() {
        demo.reset();
        return Map.of("status", "reset", "message", "Demo data was reset to its starting state.");
    }
}
