package com.magicbaits.web.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Lo que se guarda en la sesion: solo el id, el email y el rol (los datos se leen de la base). */
public record AppUserDetails(int id, String email, String passwordHash, String roleName) implements UserDetails {

	private static final long serialVersionUID = 1L;

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return roleName == null ? List.of() : List.of(new SimpleGrantedAuthority(roleName));
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return email;
	}
}
