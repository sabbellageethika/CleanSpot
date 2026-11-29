package com.cleanspot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cleaning_staff")
public class StaffMember {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 120)
	private String name;

	@Column(name = "contact_details", length = 190)
	private String contactDetails;

	@Column(nullable = false)
	private boolean active = true;

	protected StaffMember() {
	}

	public StaffMember(String name, String contactDetails) {
		this.name = name;
		this.contactDetails = contactDetails;
	}

	public void update(String name, String contactDetails) {
		this.name = name;
		this.contactDetails = contactDetails;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getContactDetails() {
		return contactDetails;
	}

	public boolean isActive() {
		return active;
	}
}
