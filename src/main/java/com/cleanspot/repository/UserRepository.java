package com.cleanspot.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleanspot.entity.User;
import com.cleanspot.entity.UserRole;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	List<User> findAllByRoleOrderByNameAsc(UserRole role);

	long countByRole(UserRole role);
}
