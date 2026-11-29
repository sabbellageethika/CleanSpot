package com.cleanspot.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "facility_feedback")
public class FacilityFeedback {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "complaint_id", nullable = false, unique = true)
	private Complaint complaint;

	@Column(nullable = false)
	private int rating;

	@Column(length = 1000)
	private String comments;

	@Column(nullable = false)
	private LocalDateTime submittedAt;

	protected FacilityFeedback() {
	}

	public FacilityFeedback(Complaint complaint, int rating, String comments) {
		this.complaint = complaint;
		this.rating = rating;
		this.comments = comments;
	}

	@PrePersist
	void prepareForInsert() {
		if (submittedAt == null) {
			submittedAt = LocalDateTime.now();
		}
	}

	public Complaint getComplaint() {
		return complaint;
	}

	public int getRating() {
		return rating;
	}

	public String getComments() {
		return comments;
	}

	public LocalDateTime getSubmittedAt() {
		return submittedAt;
	}
}
