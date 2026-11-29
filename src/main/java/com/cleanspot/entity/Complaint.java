package com.cleanspot.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.OneToOne;

@Entity
@Table(name = "complaints")
public class Complaint {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 35)
	private String trackingCode;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "citizen_id", nullable = false)
	private User citizen;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "facility_id", nullable = false)
	private Facility facility;

	@Column(nullable = false, length = 4000)
	private String description;

	@Column(name = "location_details", length = 250)
	private String locationDetails;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
	private ComplaintStatus status = ComplaintStatus.PENDING;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, columnDefinition = "varchar(10) default 'MEDIUM'")
	private ComplaintPriority priority = ComplaintPriority.MEDIUM;

	@Column(name = "assigned_staff", length = 120)
	private String assignedStaff;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "staff_member_id")
	private StaffMember staffMember;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "resolved_at")
	private LocalDateTime resolvedAt;

	@Lob
	@Column(name = "photo_data")
	private byte[] photoData;

	@Column(name = "photo_content_type", length = 50)
	private String photoContentType;

	@Lob
	@Column(name = "after_photo_data")
	private byte[] afterPhotoData;

	@Column(name = "after_photo_content_type", length = 50)
	private String afterPhotoContentType;

	@OneToMany(mappedBy = "complaint", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
	@OrderBy("createdAt ASC")
	private List<ComplaintStatusHistory> statusHistory = new ArrayList<>();

	@OneToOne(mappedBy = "complaint", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
	private FacilityFeedback feedback;

	protected Complaint() {
	}

	public Complaint(User citizen, Facility facility, String description, String locationDetails,
			ComplaintPriority priority, byte[] photoData, String photoContentType) {
		this.citizen = citizen;
		this.facility = facility;
		this.description = description;
		this.locationDetails = locationDetails;
		this.priority = priority;
		this.photoData = photoData;
		this.photoContentType = photoContentType;
	}

	@PrePersist
	void prepareForInsert() {
		if (trackingCode == null) {
			trackingCode = "CS-" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
		}
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
		if (status == null) {
			status = ComplaintStatus.PENDING;
		}
		if (priority == null) {
			priority = ComplaintPriority.MEDIUM;
		}
	}

	public void setStatus(ComplaintStatus status) {
		this.status = status;
	}

	public void recordStatus(ComplaintStatus status) {
		this.status = status;
		this.resolvedAt = status == ComplaintStatus.RESOLVED ? LocalDateTime.now() : null;
		this.statusHistory.add(new ComplaintStatusHistory(this, status));
	}

	public void assignTo(String staffName) {
		this.assignedStaff = staffName;
	}

	public void assignTo(StaffMember staffMember) {
		this.staffMember = staffMember;
		this.assignedStaff = staffMember == null ? null : staffMember.getName();
	}

	public void setAfterPhoto(byte[] data, String contentType) {
		this.afterPhotoData = data;
		this.afterPhotoContentType = contentType;
	}

	public Long getId() {
		return id;
	}

	public String getTrackingCode() {
		return trackingCode;
	}

	public User getCitizen() {
		return citizen;
	}

	public Facility getFacility() {
		return facility;
	}

	public String getDescription() {
		return description;
	}

	public String getLocationDetails() {
		return locationDetails;
	}

	public ComplaintStatus getStatus() {
		return status;
	}

	public ComplaintPriority getPriority() {
		return priority;
	}

	public String getAssignedStaff() {
		return assignedStaff;
	}

	public StaffMember getStaffMember() {
		return staffMember;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getResolvedAt() {
		return resolvedAt;
	}

	public byte[] getPhotoData() {
		return photoData;
	}

	public String getPhotoContentType() {
		return photoContentType;
	}

	public byte[] getAfterPhotoData() {
		return afterPhotoData;
	}

	public String getAfterPhotoContentType() {
		return afterPhotoContentType;
	}

	public List<ComplaintStatusHistory> getStatusHistory() {
		return statusHistory;
	}
}
