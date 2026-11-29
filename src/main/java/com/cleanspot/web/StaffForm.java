package com.cleanspot.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class StaffForm {
	@NotBlank(message = "Enter the staff member's name.")
	@Size(max = 120, message = "Name must be 120 characters or fewer.")
	private String name;

	@Size(max = 190, message = "Contact details must be 190 characters or fewer.")
	private String contactDetails;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getContactDetails() {
		return contactDetails;
	}

	public void setContactDetails(String contactDetails) {
		this.contactDetails = contactDetails;
	}
}
