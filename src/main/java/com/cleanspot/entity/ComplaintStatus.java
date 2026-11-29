package com.cleanspot.entity;

public enum ComplaintStatus {
	PENDING("Submitted"),
	ASSIGNED("Assigned"),
	IN_PROGRESS("In progress"),
	RESOLVED("Resolved");

	private final String label;

	ComplaintStatus(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}
}
