package com.cleanspot.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleanspot.entity.StaffMember;
import com.cleanspot.repository.StaffMemberRepository;
import com.cleanspot.web.StaffForm;

@Service
public class StaffService {
	private final StaffMemberRepository staffRepository;

	public StaffService(StaffMemberRepository staffRepository) {
		this.staffRepository = staffRepository;
	}

	@Transactional(readOnly = true)
	public List<StaffMember> allStaff() {
		return staffRepository.findAllByOrderByNameAsc();
	}

	@Transactional(readOnly = true)
	public List<StaffMember> activeStaff() {
		return staffRepository.findByActiveTrueOrderByNameAsc();
	}

	@Transactional(readOnly = true)
	public StaffMember findById(Long id) {
		return staffRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Staff member not found."));
	}

	@Transactional
	public StaffMember create(StaffForm form) {
		String name = form.getName().trim();
		if (staffRepository.existsByNameIgnoreCase(name)) {
			throw new IllegalArgumentException("A staff member with that name already exists.");
		}
		return staffRepository.save(new StaffMember(name, cleanContact(form.getContactDetails())));
	}

	@Transactional
	public StaffMember update(Long id, StaffForm form) {
		StaffMember staff = staffRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Staff member not found."));
		String name = form.getName().trim();
		if (staffRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
			throw new IllegalArgumentException("A staff member with that name already exists.");
		}
		staff.update(name, cleanContact(form.getContactDetails()));
		return staff;
	}

	@Transactional
	public void setActive(Long id, boolean active) {
		findById(id).setActive(active);
	}

	public static StaffForm toForm(StaffMember staff) {
		StaffForm form = new StaffForm();
		form.setName(staff.getName());
		form.setContactDetails(staff.getContactDetails());
		return form;
	}

	private String cleanContact(String contact) {
		return contact == null || contact.isBlank() ? null : contact.trim();
	}
}
