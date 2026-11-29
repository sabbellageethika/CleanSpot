package com.cleanspot.web;

import org.springframework.web.multipart.MultipartFile;

import com.cleanspot.entity.ComplaintPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ComplaintForm {
	@NotNull(message = "Select a facility.")
	private Long facilityId;

	@Size(max = 250, message = "Location details must be 250 characters or fewer.")
	private String locationDetails;

	@NotBlank(message = "Describe the cleanliness problem.")
	@Size(max = 4000, message = "Description must be 4000 characters or fewer.")
	private String description;

	@NotNull(message = "Choose a priority.")
	private ComplaintPriority priority = ComplaintPriority.MEDIUM;

	private MultipartFile photo;

	public Long getFacilityId() {
		return facilityId;
	}

	public void setFacilityId(Long facilityId) {
		this.facilityId = facilityId;
	}

	public String getLocationDetails() {
		return locationDetails;
	}

	public void setLocationDetails(String locationDetails) {
		this.locationDetails = locationDetails;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public ComplaintPriority getPriority() {
		return priority;
	}

	public void setPriority(ComplaintPriority priority) {
		this.priority = priority;
	}

	public MultipartFile getPhoto() {
		return photo;
	}

	public void setPhoto(MultipartFile photo) {
		this.photo = photo;
	}
}
