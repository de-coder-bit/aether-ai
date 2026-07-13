package com.aetherai.security;

import com.aetherai.user.Role;

import java.util.Set;

public record AuthResponse(String token, String username, Set<Role> roles, long expiresInMs) { }
