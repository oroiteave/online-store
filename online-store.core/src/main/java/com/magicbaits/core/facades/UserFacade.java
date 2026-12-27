package com.magicbaits.core.facades;

import java.util.List;

import com.magicbaits.persistence.entities.User;

public interface UserFacade {
	void registerUser(User user,String referrerCode);
	User getUserByEmail(String email);
	User getUserByid(int userId);
	void updateUser(User referrerUser);
}
