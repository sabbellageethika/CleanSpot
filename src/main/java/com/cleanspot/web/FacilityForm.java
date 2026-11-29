package com.cleanspot.web;

import com.cleanspot.entity.FacilityType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FacilityForm {
	@NotBlank
	@Size(max = 120)
	private String name;

	@NotNull
	private FacilityType type;

	@NotBlank
	@Size(max = 200)
	private String location;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public FacilityType getType() {
		return type;
	}

	public void setType(FacilityType type) {
		this.type = type;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}
}
