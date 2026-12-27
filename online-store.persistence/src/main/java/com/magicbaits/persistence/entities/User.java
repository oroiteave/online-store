package com.magicbaits.persistence.entities;

import java.math.BigDecimal;

public interface User {
	String getFirstName();
	String getLastName();
	String getPassword();
	String getEmail();
	int getId();
	BigDecimal getMoney();
	String getRoleName();
	String getPartnerCode();
	User getReferrerUser();
	
	void setFirstName(String newFirstName);
	void setLastName(String newLastName);
	void setPassword(String newPassword);
	void setEmail(String newEmail);
	void setMoney(BigDecimal newMoney);
	void setRoleName(String newRoleName);
	void setId(int newId);
	void setPartnerCode(String partnerCode);
	void setReferrerUser(User convertUserDtoToUser);
}
