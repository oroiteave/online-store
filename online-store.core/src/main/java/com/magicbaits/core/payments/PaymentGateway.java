package com.magicbaits.core.payments;

import java.math.BigDecimal;

public interface PaymentGateway {
	/** Cobra una orden ya aprobada por el comprador. Lanza PaymentException si no corresponde o falla. */
	void capture(String orderId, BigDecimal expectedAmount);
}
