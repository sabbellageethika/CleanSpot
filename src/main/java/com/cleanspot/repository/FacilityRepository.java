package com.cleanspot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleanspot.entity.Facility;

public interface FacilityRepository extends JpaRepository<Facility, Long> {
	List<Facility> findByActiveTrueOrderByNameAsc();

	List<Facility> findAllByOrderByNameAsc();

	Optional<Facility> findByIdAndActiveTrue(Long id);

	long countByActiveTrue();
}
