package com.magicbaits.core.services;

import org.springframework.stereotype.Service;

import com.magicbaits.persistence.entities.Address;

@Service
public interface PurchaseService {
	void purchaseProduct(int userId, int productId, Address address, String shippingCompany, String extraMessage, String paymentOrderId);
}
