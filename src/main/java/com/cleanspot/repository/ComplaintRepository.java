package com.cleanspot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import com.cleanspot.entity.Complaint;
import com.cleanspot.entity.ComplaintStatus;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
	List<Complaint> findByCitizen_IdOrderByCreatedAtDesc(Long citizenId);

	@Override
	@EntityGraph(attributePaths = {"statusHistory", "staffMember"})
	Optional<Complaint> findById(Long id);

	@EntityGraph(attributePaths = "statusHistory")
	Optional<Complaint> findByIdAndCitizen_Id(Long id, Long citizenId);

	List<Complaint> findAllByOrderByCreatedAtDesc();

	List<Complaint> findByStaffMember_IdOrderByCreatedAtDesc(Long staffId);

	long countByCitizen_Id(Long citizenId);

	long countByCitizen_IdAndStatus(Long citizenId, ComplaintStatus status);

	long countByStatus(ComplaintStatus status);

	long countByFacility_IdAndStatus(Long facilityId, ComplaintStatus status);

	long countByFacility_Id(Long facilityId);

	long countByStaffMember_Id(Long staffId);
}
