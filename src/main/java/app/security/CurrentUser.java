package app.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

public final class CurrentUser {
    private CurrentUser() {}

    public static boolean hasAnyRole(Authentication a, String... roles) {
        for (GrantedAuthority g : a.getAuthorities()) {
            for (String r : roles) {
                if (g.getAuthority().equals("ROLE_" + r)) return true;
            }
        }
        return false;
    }
}
