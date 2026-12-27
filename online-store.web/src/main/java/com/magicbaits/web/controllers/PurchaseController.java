package com.magicbaits.web.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.magicbaits.core.exceptions.InsufficientStockException;
import com.magicbaits.core.facades.AddressFacade;
import com.magicbaits.core.facades.PurchaseFacade;
import com.magicbaits.core.facades.UserFacade;
import com.magicbaits.core.services.PurchaseService;
import com.magicbaits.persistence.entities.Address;
import com.magicbaits.persistence.entities.Purchase;
import com.magicbaits.web.controllers.forms.AddressForm;
import com.magicbaits.web.security.AppUserDetails;
import com.magicbaits.web.utils.RelativeUrl;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Validator;

@RestController
public class PurchaseController {

	private static final Logger LOG = LoggerFactory.getLogger(PurchaseController.class);
	private static final int PAGINATION_LIMIT = 6;
	private static final Set<String> SHIPPING = Set.of("Starken", "Chilexpress", "localPickup");
	private static final Set<String> STATUSES = Set.of("CONFIRMADO", "PREPARANDO", "ENVIADO", "ENTREGADO");

	private final PurchaseService purchaseService;
	private final PurchaseFacade purchaseFacade;
	private final AddressFacade addressFacade;
	private final UserFacade userFacade;
	private final Validator validator;

	public PurchaseController(PurchaseService purchaseService, PurchaseFacade purchaseFacade,
			AddressFacade addressFacade, UserFacade userFacade, Validator validator) {
		this.purchaseService = purchaseService;
		this.purchaseFacade = purchaseFacade;
		this.addressFacade = addressFacade;
		this.userFacade = userFacade;
		this.validator = validator;
	}

	@GetMapping("/purchase")
	public List<Purchase> getPurchases() {
		return purchaseFacade.getPurchases();
	}

	@GetMapping("/purchase/pages")
	public Map<String, Object> getPurchasesWithPagesLimit(@RequestParam int page) {
		List<Purchase> purchases = purchaseFacade.getPurchasesForPageWithLimit(page, PAGINATION_LIMIT);
		return Map.of("purchases", purchases,
				"userEmails", purchases.stream().map(p -> String.valueOf(p.getCustomerEmail())).toList(),
				"numberOfPages", purchaseFacade.numberOfPagesForPurchases(PAGINATION_LIMIT));
	}

	@GetMapping("/purchase/user")
	public Map<String, Object> getPurchasesByUserWithPagesLimit(@RequestParam int page,
			@AuthenticationPrincipal AppUserDetails principal) {
		return Map.of("purchases",
				purchaseFacade.getPurchasesForPageWithLimitByUserId(page, PAGINATION_LIMIT, principal.id()),
				"numberOfPages", purchaseFacade.numberOfPagesForPurchasesByUserId(PAGINATION_LIMIT, principal.id()));
	}

	@PutMapping("/purchase")
	public String updateStatus(@RequestParam int purchaseId, @RequestParam String newStatus) {
		if (!STATUSES.contains(newStatus)) {
			throw new IllegalArgumentException("Estado no valido");
		}
		Purchase purchase = purchaseFacade.getPurchaseById(purchaseId);
		if (purchase == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La compra no existe");
		}
		purchase.setStatus(newStatus);
		return purchaseFacade.updatePurchase(purchase) ? "cambio del status exitoso" : "error al cambiar el status";
	}

	@PostMapping("/purchase")
	public void purchase(@AuthenticationPrincipal AppUserDetails principal, @RequestParam int productId,
			@RequestParam(defaultValue = "false") boolean useSaveAddress,
			@RequestParam(name = "flexRadioDefault") String shippingCompany,
			@RequestParam(required = false) String extraMessage, @RequestParam(required = false) String orderId,
			@RequestParam(required = false) String address1, @RequestParam(required = false) String address2,
			@RequestParam(required = false) String city, @RequestParam(required = false) String phone,
			@RequestParam(required = false) Integer houseNumber, @RequestParam(required = false) Integer postalCode,
			HttpServletResponse response) throws IOException {
		String result = "transaction-approve.html";
		try {
			if (!SHIPPING.contains(shippingCompany) || (extraMessage != null && extraMessage.length() > 255)) {
				throw new IllegalArgumentException("Datos de envio no validos");
			}
			Address address = null;
			if (!"localPickup".equals(shippingCompany)) {
				address = useSaveAddress ? addressFacade.getAddressByUserId(principal.id())
						: saveAddress(principal.id(),
								new AddressForm(address1, address2, city, phone, houseNumber, postalCode));
				if (address == null) {
					throw new IllegalArgumentException("No hay direccion de envio");
				}
			}
			purchaseService.purchaseProduct(principal.id(), productId, address, shippingCompany, extraMessage, orderId);
		} catch (InsufficientStockException e) {
			result = "out-of-stock.html";
		} catch (RuntimeException e) {
			LOG.warn("Compra rechazada para el usuario {}: {}", principal.id(), e.getMessage(), e);
			result = "transaction-fail.html";
		}
		response.sendRedirect(RelativeUrl.to("/purchase", result));
	}

	private Address saveAddress(int userId, AddressForm form) {
		if (!validator.validate(form).isEmpty()) {
			throw new IllegalArgumentException("Direccion incompleta o no valida");
		}
		Address address = form.toAddress(userFacade.getUserByid(userId));
		Address current = addressFacade.getAddressByUserId(userId);
		if (current == null) {
			address.setId(addressFacade.saveAddress(address));
		} else {
			address.setId(current.getId());
			addressFacade.updateAddress(address);
		}
		return address;
	}

	@DeleteMapping("/purchase")
	public String deletePurchase(@RequestParam int id) {
		if (!purchaseFacade.deletePurchase(id)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Error al borrar la compra");
		}
		return "Compra eliminada";
	}
}
