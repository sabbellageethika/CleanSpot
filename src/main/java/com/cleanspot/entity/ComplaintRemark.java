package com.cleanspot.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "complaint_remarks")
public class ComplaintRemark {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "complaint_id", nullable = false)
	private Complaint complaint;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "admin_id", nullable = false)
	private User admin;

	@Column(nullable = false, length = 2000)
	private String message;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	protected ComplaintRemark() {
	}

	public ComplaintRemark(Complaint complaint, User admin, String message) {
		this.complaint = complaint;
		this.admin = admin;
		this.message = message;
	}

	@PrePersist
	void prepareForInsert() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public User getAdmin() {
		return admin;
	}

	public String getMessage() {
		return message;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
