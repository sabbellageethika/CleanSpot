package com.cleanspot.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleanspot.entity.ComplaintRemark;

public interface ComplaintRemarkRepository extends JpaRepository<ComplaintRemark, Long> {
	List<ComplaintRemark> findByComplaint_IdOrderByCreatedAtAsc(Long complaintId);
}
