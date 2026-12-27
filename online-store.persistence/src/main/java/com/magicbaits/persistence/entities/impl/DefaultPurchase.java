package com.magicbaits.persistence.entities.impl;


import java.util.List;

import com.magicbaits.persistence.entities.Address;
import com.magicbaits.persistence.entities.Product;
import com.magicbaits.persistence.entities.Purchase;

public class DefaultPurchase implements Purchase{
	
	private int id;
	private List<Product> products;
	private int customerId;
	private String customerEmail;
	private String paymentOrderId;
	private Address address;
	private String shippingCompany;
	private String extraMessage;
	private String status;


	
	public int getId() {
		return id;
	}
	
	public void setId(int id) {
		this.id = id;
	}
	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getShippingCompany() {
		return shippingCompany;
	}

	public void setShippingCompany(String shippingCompany) {
		this.shippingCompany = shippingCompany;
	}

	public String getExtraMessage() {
		return extraMessage;
	}

	public void setExtraMessage(String extraMessage) {
		this.extraMessage = extraMessage;
	}

	public String getCustomerEmail() {
		return customerEmail;
	}
	public void setCustomerEmail(String customerEmail) {
		this.customerEmail = customerEmail;
	}
	@Override
	public void setProducts(List<Product> products) {
		if (products == null) {
			return;
		}
		this.products = products;
	}

	@Override
	public List<Product> getProducts() {
		return products;
	}
	
	@Override
	public void setCustomerId(int customerId) {
		this.customerId = customerId;
	}


	@Override
	public int getCustomerId() {
		return this.customerId;
	}
	
	@Override
	public Address getAddress() {
		return address;
	}
	
	@Override
	public void setAddress(Address address) {
		this.address = address;
	}
	
	@Override
	public String toString() {
		return "Order: customer id - " + this.customerId + "\t" + 
				"products - " + (this.products);
	}



	public String getPaymentOrderId() {
		return paymentOrderId;
	}
	public void setPaymentOrderId(String paymentOrderId) {
		this.paymentOrderId = paymentOrderId;
	}
}
