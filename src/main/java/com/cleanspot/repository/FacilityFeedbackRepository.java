package com.cleanspot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleanspot.entity.FacilityFeedback;

public interface FacilityFeedbackRepository extends JpaRepository<FacilityFeedback, Long> {
	List<FacilityFeedback> findAllByOrderBySubmittedAtDesc();

	boolean existsByComplaint_Id(Long complaintId);

	Optional<FacilityFeedback> findByComplaint_Id(Long complaintId);

	List<FacilityFeedback> findByComplaint_Citizen_IdOrderBySubmittedAtDesc(Long citizenId);

	@Query("select avg(f.rating) from FacilityFeedback f where f.complaint.facility.id = :facilityId")
	Double averageRatingForFacility(@Param("facilityId") Long facilityId);
}
