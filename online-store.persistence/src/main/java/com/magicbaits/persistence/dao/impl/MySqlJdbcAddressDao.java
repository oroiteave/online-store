package com.magicbaits.persistence.dao.impl;

import java.sql.Statement;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import com.magicbaits.persistence.dao.AddressDao;
import com.magicbaits.persistence.dto.AddressDto;
import com.magicbaits.persistence.dto.UserDto;

@Repository
public class MySqlJdbcAddressDao implements AddressDao {

	private static final RowMapper<AddressDto> ADDRESS = (rs, row) -> {
		AddressDto address = new AddressDto();
		address.setId(rs.getInt("id"));
		UserDto user = new UserDto();
		user.setId(rs.getInt("fk_adress_user"));
		address.setUser(user);
		address.setFirstDirection(rs.getString("direction_1"));
		address.setSecondDirection(rs.getString("direction_2"));
		address.setCity(rs.getString("city"));
		address.setHouseNumber(rs.getInt("number"));
		address.setPostalCode(rs.getInt("postal_code"));
		address.setPhoneNumber(rs.getString("phone_number"));
		return address;
	};

	private final JdbcTemplate jdbc;

	public MySqlJdbcAddressDao(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public int saveAddress(AddressDto address) {
		GeneratedKeyHolder key = new GeneratedKeyHolder();
		jdbc.update(connection -> {
			var ps = connection.prepareStatement("INSERT INTO address (fk_adress_user, direction_1, direction_2, "
					+ "city, number, postal_code, phone_number) VALUES (?,?,?,?,?,?,?)",
					Statement.RETURN_GENERATED_KEYS);
			ps.setObject(1, address.getUser() == null ? null : address.getUser().getId());
			ps.setString(2, address.getFirstDirection());
			ps.setString(3, address.getSecondDirection());
			ps.setString(4, address.getCity());
			ps.setInt(5, address.getHouseNumber());
			ps.setInt(6, address.getPostalCode());
			ps.setString(7, address.getPhoneNumber());
			return ps;
		}, key);
		return key.getKey().intValue();
	}

	@Override
	public AddressDto getAddressByPurchaseId(int purchaseId) {
		return jdbc.query("SELECT a.* FROM address a JOIN purchase p ON p.fk_purchase_address = a.id WHERE p.id = ?",
				ADDRESS, purchaseId).stream().findFirst().orElse(null);
	}

	@Override
	public AddressDto getAddressByUserId(int userId) {
		return jdbc.query("SELECT * FROM address WHERE fk_adress_user = ? ORDER BY id LIMIT 1", ADDRESS, userId)
				.stream().findFirst().orElse(null);
	}

	@Override
	public boolean updateAddress(AddressDto address) {
		return jdbc.update("UPDATE address SET direction_1 = ?, direction_2 = ?, city = ?, number = ?, "
				+ "postal_code = ?, phone_number = ? WHERE id = ?", address.getFirstDirection(),
				address.getSecondDirection(), address.getCity(), address.getHouseNumber(), address.getPostalCode(),
				address.getPhoneNumber(), address.getId()) > 0;
	}

	@Override
	public boolean existAddressByUserId(int userId) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM address WHERE fk_adress_user = ?", Integer.class, userId) > 0;
	}
}
