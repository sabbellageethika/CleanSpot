package com.cleanspot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "facilities")
public class Facility {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String name;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 30, columnDefinition = "varchar(30)")
	private FacilityType type;

	@Column(nullable = false, length = 200)
	private String location;

	@Column(nullable = false)
	private boolean active = true;

	protected Facility() {
	}

	public Facility(String name, FacilityType type, String location) {
		this.name = name;
		this.type = type;
		this.location = location;
	}

	public void update(String name, FacilityType type, String location) {
		this.name = name;
		this.type = type;
		this.location = location;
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

	public FacilityType getType() {
		return type;
	}

	public String getLocation() {
		return location;
	}

	public boolean isActive() {
		return active;
	}
}
