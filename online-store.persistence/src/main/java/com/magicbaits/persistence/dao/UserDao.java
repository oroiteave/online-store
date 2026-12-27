package com.magicbaits.persistence.dao;

import com.magicbaits.persistence.dto.UserDto;

public interface UserDao {

	boolean saveUser(UserDto user);

	UserDto getUserByEmail(String userEmail);

	UserDto getUserById(int id);

	UserDto getUserByPartnerCode(String partnerCode);

	/** No modifica el referido: solo se asigna al registrarse. */
	void updateUser(UserDto user);
}
