package com.magicbaits.persistence.dao.impl;

import static com.magicbaits.persistence.dao.impl.RowMappers.PRODUCT;
import static com.magicbaits.persistence.dao.impl.RowMappers.PRODUCT_COLUMNS;
import static com.magicbaits.persistence.dao.impl.RowMappers.PRODUCT_JOINS;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.magicbaits.persistence.dao.PurchaseDao;
import com.magicbaits.persistence.dto.AddressDto;
import com.magicbaits.persistence.dto.ProductDto;
import com.magicbaits.persistence.dto.PurchaseDto;
import com.magicbaits.persistence.dto.UserDto;

@Repository
public class MySqlJdbcPurchaseDao implements PurchaseDao {

	private static final String SELECT = "SELECT p.id, p.fk_purchase_user, p.shipping_company, p.extra_message, "
			+ "p.status, p.payment_order_id, u.email, a.id AS address_id, a.direction_1, a.direction_2, a.city, "
			+ "a.number, a.postal_code, a.phone_number FROM purchase p "
			+ "LEFT JOIN user u ON u.id = p.fk_purchase_user LEFT JOIN address a ON a.id = p.fk_purchase_address ";

	private static final RowMapper<PurchaseDto> PURCHASE = (rs, row) -> {
		PurchaseDto purchase = new PurchaseDto();
		purchase.setId(rs.getInt("id"));
		UserDto user = new UserDto();
		user.setId(rs.getInt("fk_purchase_user"));
		user.setEmail(rs.getString("email"));
		purchase.setUserDto(user);
		int addressId = rs.getInt("address_id");
		if (!rs.wasNull()) {
			AddressDto address = new AddressDto();
			address.setId(addressId);
			address.setFirstDirection(rs.getString("direction_1"));
			address.setSecondDirection(rs.getString("direction_2"));
			address.setCity(rs.getString("city"));
			address.setHouseNumber(rs.getInt("number"));
			address.setPostalCode(rs.getInt("postal_code"));
			address.setPhoneNumber(rs.getString("phone_number"));
			purchase.setAddressDto(address);
		}
		purchase.setShippingCompany(rs.getString("shipping_company"));
		purchase.setExtraMessage(rs.getString("extra_message"));
		purchase.setStatus(rs.getString("status"));
		purchase.setPaymentOrderId(rs.getString("payment_order_id"));
		purchase.setProductDtos(new ArrayList<>());
		return purchase;
	};

	private final JdbcTemplate jdbc;

	public MySqlJdbcPurchaseDao(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	@Transactional
	public boolean savePurchase(PurchaseDto purchase) {
		GeneratedKeyHolder key = new GeneratedKeyHolder();
		jdbc.update(connection -> {
			var ps = connection.prepareStatement("INSERT INTO purchase (fk_purchase_user, fk_purchase_address, "
					+ "shipping_company, extra_message, status, payment_order_id) VALUES (?,?,?,?,?,?)",
					Statement.RETURN_GENERATED_KEYS);
			ps.setInt(1, purchase.getUserDto().getId());
			ps.setObject(2, purchase.getAddressDto() == null ? null : purchase.getAddressDto().getId());
			ps.setString(3, purchase.getShippingCompany());
			ps.setString(4, purchase.getExtraMessage());
			ps.setString(5, purchase.getStatus());
			ps.setString(6, purchase.getPaymentOrderId()); // unico: una orden no paga dos compras
			return ps;
		}, key);
		for (ProductDto product : purchase.getProductDtos()) {
			jdbc.update("INSERT INTO purchase_product (purchase_id, product_id) VALUES (?, ?)",
					key.getKey().intValue(), product.getId());
		}
		return true;
	}

	@Override
	public List<PurchaseDto> getPurchases() {
		return withProducts(jdbc.query(SELECT + "ORDER BY p.id", PURCHASE));
	}

	@Override
	public PurchaseDto getPurchaseById(int id) {
		return withProducts(jdbc.query(SELECT + "WHERE p.id = ?", PURCHASE, id)).stream().findFirst().orElse(null);
	}

	@Override
	public List<PurchaseDto> getPurchasePaginationLimit(int page, int paginationLimit) {
		return withProducts(jdbc.query(SELECT + "ORDER BY p.id LIMIT ?, ?", PURCHASE,
				RowMappers.offset(page, paginationLimit), paginationLimit));
	}

	@Override
	public List<PurchaseDto> getPurchasePaginationLimitByUserId(int page, int paginationLimit, int userId) {
		return withProducts(jdbc.query(SELECT + "WHERE p.fk_purchase_user = ? ORDER BY p.id LIMIT ?, ?", PURCHASE,
				userId, RowMappers.offset(page, paginationLimit), paginationLimit));
	}

	/** Carga los productos de todas las compras con una unica consulta. */
	private List<PurchaseDto> withProducts(List<PurchaseDto> purchases) {
		if (purchases.isEmpty()) {
			return purchases;
		}
		Map<Integer, PurchaseDto> byId = new LinkedHashMap<>();
		purchases.forEach(purchase -> byId.put(purchase.getId(), purchase));
		String marks = String.join(",", Collections.nCopies(byId.size(), "?"));
		jdbc.query("SELECT pp.purchase_id, " + PRODUCT_COLUMNS
				+ " FROM purchase_product pp JOIN product pr ON pr.id = pp.product_id " + PRODUCT_JOINS
				+ " WHERE pp.purchase_id IN (" + marks + ")",
				rs -> {
					byId.get(rs.getInt("purchase_id")).getProductDtos().add(PRODUCT.mapRow(rs, 0));
				}, byId.keySet().toArray());
		return purchases;
	}

	@Override
	public boolean updatePurchase(PurchaseDto purchase) {
		return jdbc.update("UPDATE purchase SET status = ? WHERE id = ?", purchase.getStatus(), purchase.getId()) > 0;
	}

	@Override
	public int getPurchaseCount() {
		return jdbc.queryForObject("SELECT COUNT(*) FROM purchase", Integer.class);
	}

	@Override
	public int getPurchaseCountByUserId(int id) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM purchase WHERE fk_purchase_user = ?", Integer.class, id);
	}

	@Override
	public boolean deletePurchaseById(int id) {
		// purchase_product se borra en cascada
		return jdbc.update("DELETE FROM purchase WHERE id = ?", id) > 0;
	}
}
