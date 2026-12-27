package com.magicbaits.web.controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.magicbaits.core.facades.AddressFacade;
import com.magicbaits.core.facades.UserFacade;
import com.magicbaits.persistence.entities.Address;
import com.magicbaits.web.controllers.forms.AddressForm;
import com.magicbaits.web.security.AppUserDetails;

import jakarta.validation.Valid;

@RestController
public class AddressController {

	private final AddressFacade addressFacade;
	private final UserFacade userFacade;

	public AddressController(AddressFacade addressFacade, UserFacade userFacade) {
		this.addressFacade = addressFacade;
		this.userFacade = userFacade;
	}

	@GetMapping("/address/user")
	public Address getUserAddress(@AuthenticationPrincipal AppUserDetails principal) {
		return addressFacade.getAddressByUserId(principal.id());
	}

	@GetMapping("/address/purchase")
	public Address getAddressByPurchaseId(@RequestParam int purchaseId) {
		return addressFacade.getAddresByPurchaseId(purchaseId);
	}

	@PutMapping("/address")
	public String createOrPutAddress(@AuthenticationPrincipal AppUserDetails principal, @Valid AddressForm form) {
		Address address = form.toAddress(userFacade.getUserByid(principal.id()));
		Address current = addressFacade.getAddressByUserId(principal.id());
		if (current == null) {
			addressFacade.saveAddress(address);
		} else {
			address.setId(current.getId());
			addressFacade.updateAddress(address);
		}
		return "Direccion modificada con exito";
	}
}
