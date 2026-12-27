package com.magicbaits.web.controllers.forms;

import com.magicbaits.persistence.entities.Address;
import com.magicbaits.persistence.entities.User;
import com.magicbaits.persistence.entities.impl.DefaultAddress;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AddressForm(
		@NotBlank(message = "La direccion es obligatoria") @Size(max = 150) String address1,
		@Size(max = 150) String address2,
		@NotBlank(message = "La ciudad es obligatoria") @Size(max = 50) String city,
		@NotBlank(message = "El telefono es obligatorio") @Size(max = 20) String phone,
		@NotNull(message = "El numero de casa es obligatorio") @Positive Integer houseNumber,
		@NotNull(message = "El codigo postal es obligatorio") @Positive Integer postalCode) {

	public Address toAddress(User user) {
		Address address = new DefaultAddress();
		address.setUser(user);
		address.setFirstDirection(address1);
		address.setSecondDirection(address2);
		address.setCity(city);
		address.setPhoneNumber(phone);
		address.setHouseNumber(houseNumber);
		address.setPostalCode(postalCode);
		return address;
	}
}
