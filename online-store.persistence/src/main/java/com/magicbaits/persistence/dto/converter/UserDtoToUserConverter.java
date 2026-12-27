package com.magicbaits.persistence.dto.converter;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.magicbaits.persistence.dto.UserDto;
import com.magicbaits.persistence.entities.User;
import com.magicbaits.persistence.entities.impl.DefaultUser;

@Component
public class UserDtoToUserConverter {
	@Autowired
	private RoleDtoToRoleConverter roleConverter;

	public UserDto convertUserIdToUserDtoWithOnlyId(int customerId) {
		UserDto userDto = new UserDto();
		userDto.setId(customerId);
		return userDto;
	}
	
	public User convertUserDtoToUser(UserDto userDto) {
		if (userDto == null) {
			return null;
		}
		User user = new DefaultUser();
		user.setEmail(userDto.getEmail());
		user.setPassword(userDto.getPassword());
		user.setId(userDto.getId());
		user.setFirstName(userDto.getFirstName());
		user.setLastName(userDto.getLastName());
		if (userDto.getRoleDto() != null) {
			user.setRoleName(userDto.getRoleDto().getRoleName());
		}
		user.setMoney(userDto.getMoney());
		user.setPartnerCode(userDto.getPartnerCode());
		if (userDto.getReferrerUser() != null) {
			User referrer = new DefaultUser();
			referrer.setId(userDto.getReferrerUser().getId());
			user.setReferrerUser(referrer);
		}
		
		return user;
	}
	
	public UserDto convertUserToUserDto(User user) {
		if(user == null) {
			return null;
		}
		
		UserDto userDto = new UserDto();
		userDto.setId(user.getId());
		userDto.setEmail(user.getEmail());
		userDto.setFirstName(user.getFirstName());
		userDto.setLastName(user.getLastName());
		userDto.setPassword(user.getPassword());
		userDto.setRoleDto(roleConverter.convertRoleNameToRoleDtoWithOnlyRoleName(user.getRoleName()));
		userDto.setMoney(user.getMoney());
		userDto.setPartnerCode(user.getPartnerCode());
		userDto.setReferrerUser(convertUserToUserDto(user.getReferrerUser()));
		
		return userDto;
	}


}
