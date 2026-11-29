package com.cleanspot.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "complaint_status_history")
public class ComplaintStatusHistory {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "complaint_id", nullable = false)
	private Complaint complaint;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ComplaintStatus status;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	protected ComplaintStatusHistory() {
	}

	public ComplaintStatusHistory(Complaint complaint, ComplaintStatus status) {
		this.complaint = complaint;
		this.status = status;
	}

	@PrePersist
	void prepareForInsert() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public ComplaintStatus getStatus() {
		return status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
