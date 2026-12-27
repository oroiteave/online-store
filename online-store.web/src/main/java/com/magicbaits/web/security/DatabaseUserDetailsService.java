package com.magicbaits.web.security;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.magicbaits.core.facades.UserFacade;
import com.magicbaits.persistence.entities.User;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

	private final UserFacade userFacade;

	public DatabaseUserDetailsService(UserFacade userFacade) {
		this.userFacade = userFacade;
	}

	@Override
	public AppUserDetails loadUserByUsername(String email) {
		User user = userFacade.getUserByEmail(email);
		if (user == null) {
			throw new UsernameNotFoundException("Usuario no encontrado");
		}
		return new AppUserDetails(user.getId(), user.getEmail(), user.getPassword(), user.getRoleName());
	}
}
