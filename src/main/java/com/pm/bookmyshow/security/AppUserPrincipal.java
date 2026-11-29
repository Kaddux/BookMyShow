package com.pm.bookmyshow.security;

import com.pm.bookmyshow.model.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Authenticated user exposed to controllers. Carries the database id so request
 * handlers never have to trust a client-supplied {@code userId}.
 */
@Getter
public class AppUserPrincipal implements UserDetails {

    private final UUID userId;
    private final String email;
    private final String name;
    private final String password;

    public AppUserPrincipal(User user) {
        this.userId = user.getUserId();
        this.email = user.getEmail();
        this.name = user.getName();
        this.password = user.getPassword();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public String getUsername() {
        return email;
    }
}
