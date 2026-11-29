package com.cleanspot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleanspot.entity.StaffMember;

public interface StaffMemberRepository extends JpaRepository<StaffMember, Long> {
	List<StaffMember> findAllByOrderByNameAsc();

	List<StaffMember> findByActiveTrueOrderByNameAsc();

	Optional<StaffMember> findByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
