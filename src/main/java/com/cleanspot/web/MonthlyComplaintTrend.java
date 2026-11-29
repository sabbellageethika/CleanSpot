package com.cleanspot.web;

public class MonthlyComplaintTrend {
	private final String label;
	private final long complaintCount;
	private final long resolvedCount;
	private final int complaintWidth;
	private final int resolvedWidth;

	public MonthlyComplaintTrend(String label, long complaintCount, long resolvedCount,
			int complaintWidth, int resolvedWidth) {
		this.label = label;
		this.complaintCount = complaintCount;
		this.resolvedCount = resolvedCount;
		this.complaintWidth = complaintWidth;
		this.resolvedWidth = resolvedWidth;
	}

	public String getLabel() {
		return label;
	}

	public long getComplaintCount() {
		return complaintCount;
	}

	public long getResolvedCount() {
		return resolvedCount;
	}

	public int getComplaintWidth() {
		return complaintWidth;
	}

	public int getResolvedWidth() {
		return resolvedWidth;
	}
}
