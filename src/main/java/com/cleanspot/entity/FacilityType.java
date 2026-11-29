package com.cleanspot.entity;

public enum FacilityType {
	PUBLIC_TOILET("Public toilet"),
	PARK("Park"),
	BUS_STAND("Bus stand"),
	COMMUNITY_HALL("Community hall"),
	HOSPITAL("Hospital"),
	OTHER("Other");

	private final String label;

	FacilityType(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}
}
