package app.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * A small in-memory limit on login and sign-up, per client address, so one person cannot guess passwords
 * or fill the demo with accounts. The limits are generous for a classroom: a whole class may share one
 * campus address. A real system would use a shared store (for example Redis) so the limit works across servers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RateLimitFilter extends OncePerRequestFilter {
    private record Window(long start, int count) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;
    private final int loginLimit;
    private final int registerLimit;
    private final long windowMillis = Duration.ofMinutes(1).toMillis();

    public RateLimitFilter(ObjectMapper mapper,
                           @org.springframework.beans.factory.annotation.Value("${app.rate-limit.login-per-minute:120}") int loginLimit,
                           @org.springframework.beans.factory.annotation.Value("${app.rate-limit.register-per-minute:30}") int registerLimit) {
        this.mapper = mapper;
        this.loginLimit = loginLimit;
        this.registerLimit = registerLimit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        int limit = 0;
        if ("POST".equals(req.getMethod())) {
            if (path.equals("/api/auth/login")) limit = loginLimit;
            else if (path.equals("/api/auth/register")) limit = registerLimit;
        }
        if (limit > 0 && tooMany(path + "|" + clientAddress(req), limit)) {
            ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Please wait a minute and try again.");
            p.setTitle("Too many requests");
            p.setType(URI.create("about:blank"));
            res.setStatus(429);
            res.setHeader("Retry-After", "60");
            res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            mapper.writeValue(res.getOutputStream(), p);
            return;
        }
        chain.doFilter(req, res);
    }

    private boolean tooMany(String key, int limit) {
        long now = System.currentTimeMillis();
        if (windows.size() > 10_000) windows.entrySet().removeIf(e -> now - e.getValue().start() > windowMillis);
        Window w = windows.merge(key, new Window(now, 1),
                (old, fresh) -> now - old.start() > windowMillis ? fresh : new Window(old.start(), old.count() + 1));
        return w.count() > limit;
    }

    /** Behind a proxy (Render) the real client address is the first value of X-Forwarded-For. */
    private String clientAddress(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        return fwd != null && !fwd.isBlank() ? fwd.split(",")[0].trim() : req.getRemoteAddr();
    }
}
