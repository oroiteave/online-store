package com.magicbaits.persistence.dao.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.magicbaits.persistence.dao.UserDao;
import com.magicbaits.persistence.dto.RoleDto;
import com.magicbaits.persistence.dto.UserDto;

@Repository
public class MySqlJdbcUserDao implements UserDao {

	private static final String SELECT = "SELECT u.*, r.role_name FROM user u "
			+ "LEFT JOIN role r ON r.id = u.fk_user_role ";

	private static final String ROLE_ID = "(SELECT id FROM role WHERE role_name = ?)";

	private static final RowMapper<UserDto> USER = (rs, row) -> {
		UserDto user = new UserDto();
		user.setId(rs.getInt("id"));
		user.setFirstName(rs.getString("first_name"));
		user.setLastName(rs.getString("last_name"));
		user.setEmail(rs.getString("email"));
		user.setMoney(rs.getBigDecimal("money"));
		user.setPassword(rs.getString("password"));
		user.setPartnerCode(rs.getString("partner_code"));
		if (rs.getString("role_name") != null) {
			RoleDto role = new RoleDto();
			role.setId(rs.getInt("fk_user_role"));
			role.setRoleName(rs.getString("role_name"));
			user.setRoleDto(role);
		}
		int referrerId = rs.getInt("referrer_user_id");
		if (!rs.wasNull()) {
			UserDto referrer = new UserDto();
			referrer.setId(referrerId);
			user.setReferrerUser(referrer);
		}
		return user;
	};

	private final JdbcTemplate jdbc;

	public MySqlJdbcUserDao(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public boolean saveUser(UserDto user) {
		return jdbc.update("INSERT INTO user (first_name, last_name, email, fk_user_role, money, password, "
				+ "partner_code, referrer_user_id) VALUES (?, ?, ?, " + ROLE_ID + ", ?, ?, ?, ?)",
				user.getFirstName(), user.getLastName(), user.getEmail(), roleName(user), user.getMoney(),
				user.getPassword(), user.getPartnerCode(),
				user.getReferrerUser() == null ? null : user.getReferrerUser().getId()) > 0;
	}

	@Override
	public void updateUser(UserDto user) {
		jdbc.update("UPDATE user SET first_name = ?, last_name = ?, email = ?, fk_user_role = " + ROLE_ID
				+ ", money = ?, password = ?, partner_code = ? WHERE id = ?", user.getFirstName(), user.getLastName(),
				user.getEmail(), roleName(user), user.getMoney(), user.getPassword(), user.getPartnerCode(),
				user.getId());
	}

	@Override
	public UserDto getUserByEmail(String userEmail) {
		return first("WHERE u.email = ?", userEmail);
	}

	@Override
	public UserDto getUserById(int id) {
		return first("WHERE u.id = ?", id);
	}

	@Override
	public UserDto getUserByPartnerCode(String partnerCode) {
		return first("WHERE u.partner_code = ?", partnerCode);
	}

	private UserDto first(String where, Object value) {
		return jdbc.query(SELECT + where, USER, value).stream().findFirst().orElse(null);
	}

	private static String roleName(UserDto user) {
		return user.getRoleDto() == null ? null : user.getRoleDto().getRoleName();
	}
}
