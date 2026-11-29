package com.cleanspot.web;

import com.cleanspot.entity.Facility;

public class FacilitySummary {
	private final Facility facility;
	private final int cleanlinessScore;
	private final double averageRating;
	private final long complaintCount;

	public FacilitySummary(Facility facility, int cleanlinessScore, double averageRating, long complaintCount) {
		this.facility = facility;
		this.cleanlinessScore = cleanlinessScore;
		this.averageRating = averageRating;
		this.complaintCount = complaintCount;
	}

	public Facility getFacility() {
		return facility;
	}

	public int getCleanlinessScore() {
		return cleanlinessScore;
	}

	public double getAverageRating() {
		return averageRating;
	}

	public long getComplaintCount() {
		return complaintCount;
	}

	public boolean isNeedsAttention() {
		return cleanlinessScore < 70;
	}
}
