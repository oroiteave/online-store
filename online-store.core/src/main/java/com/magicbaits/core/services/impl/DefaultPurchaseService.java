package com.magicbaits.core.services.impl;


import com.magicbaits.core.payments.PaymentGateway;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.magicbaits.core.exceptions.InsufficientStockException;
import com.magicbaits.core.facades.ProductFacade;
import com.magicbaits.core.facades.PurchaseFacade;
import com.magicbaits.core.services.PurchaseService;
import com.magicbaits.persistence.entities.Address;
import com.magicbaits.persistence.entities.Product;
import com.magicbaits.persistence.entities.Purchase;
import com.magicbaits.persistence.entities.impl.DefaultPurchase;

@Service
public class DefaultPurchaseService implements PurchaseService{

	@Autowired
    private ProductFacade productFacade;

	@Autowired
    private PurchaseFacade purchaseFacade;

	@Autowired
	private PaymentGateway paymentGateway;
    
    @Transactional(rollbackFor = Exception.class)
	@Override
	public void purchaseProduct(int userId, int productId, Address address, String shippingCompany,
			String extraMessage, String paymentOrderId) {
		boolean stockDecremented = productFacade.decrementStock(productId);
        if (!stockDecremented) {
            throw new InsufficientStockException("El producto está agotado");
        }

        // Obtener el producto actualizado
        Product product = productFacade.getProductById(productId);

        // Crear la compra
        Purchase purchase = new DefaultPurchase();
        purchase.setCustomerId(userId);
        purchase.setShippingCompany(shippingCompany);
        purchase.setExtraMessage(extraMessage);
        purchase.setStatus("CONFIRMADO");
        purchase.setPaymentOrderId(paymentOrderId == null || paymentOrderId.isBlank() ? null : paymentOrderId);
        purchase.setProducts(Collections.singletonList(product));

        if (address != null) {
            purchase.setAddress(address);
        }

        if (!purchaseFacade.addPurchase(purchase)) {
            throw new RuntimeException("No se pudo registrar la compra");
        }

        // Se cobra al final: si el pago falla se revierten el stock y la compra
        paymentGateway.capture(paymentOrderId, product.getPrice());
	}
}
