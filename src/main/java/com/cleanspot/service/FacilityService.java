package com.cleanspot.service;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleanspot.entity.ComplaintStatus;
import com.cleanspot.entity.Facility;
import com.cleanspot.entity.FacilityType;
import com.cleanspot.repository.ComplaintRepository;
import com.cleanspot.repository.FacilityFeedbackRepository;
import com.cleanspot.repository.FacilityRepository;
import com.cleanspot.web.FacilityForm;
import com.cleanspot.web.FacilitySummary;

@Service
public class FacilityService {
	private final FacilityRepository facilityRepository;
	private final ComplaintRepository complaintRepository;
	private final FacilityFeedbackRepository feedbackRepository;

	public FacilityService(FacilityRepository facilityRepository, ComplaintRepository complaintRepository,
			FacilityFeedbackRepository feedbackRepository) {
		this.facilityRepository = facilityRepository;
		this.complaintRepository = complaintRepository;
		this.feedbackRepository = feedbackRepository;
	}

	@Transactional(readOnly = true)
	public List<Facility> activeFacilities() {
		return facilityRepository.findByActiveTrueOrderByNameAsc();
	}

	@Transactional(readOnly = true)
	public List<Facility> allFacilities() {
		return facilityRepository.findAllByOrderByNameAsc();
	}

	@Transactional(readOnly = true)
	public List<FacilitySummary> publicSummaries(String query, FacilityType type) {
		String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		return activeFacilities().stream()
				.filter(facility -> type == null || facility.getType() == type)
				.filter(facility -> normalizedQuery.isEmpty()
						|| facility.getName().toLowerCase(Locale.ROOT).contains(normalizedQuery)
						|| facility.getLocation().toLowerCase(Locale.ROOT).contains(normalizedQuery))
				.map(this::summary)
				.collect(Collectors.toList());
	}

	@Transactional(readOnly = true)
	public List<FacilitySummary> allSummaries() {
		return allFacilities().stream().map(this::summary).collect(Collectors.toList());
	}

	private FacilitySummary summary(Facility facility) {
		long total = complaintRepository.countByFacility_Id(facility.getId());
		long pending = complaintRepository.countByFacility_IdAndStatus(facility.getId(), ComplaintStatus.PENDING);
		long assigned = complaintRepository.countByFacility_IdAndStatus(facility.getId(), ComplaintStatus.ASSIGNED);
		long inProgress = complaintRepository.countByFacility_IdAndStatus(facility.getId(), ComplaintStatus.IN_PROGRESS);
		Double average = feedbackRepository.averageRatingForFacility(facility.getId());
		double averageRating = average == null ? 0.0 : average;
		double feedbackAdjustment = average == null ? 0 : (averageRating - 3.0) * 3.0;
		int score = (int) Math.round(Math.max(0, Math.min(100,
				100 - pending * 12 - assigned * 8 - inProgress * 4 + feedbackAdjustment)));
		return new FacilitySummary(facility, score, averageRating, total);
	}

	@Transactional
	public Facility create(FacilityForm form) {
		return facilityRepository.save(new Facility(form.getName().trim(), form.getType(), form.getLocation().trim()));
	}

	@Transactional
	public Facility update(Long id, FacilityForm form) {
		Facility facility = facilityRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Facility not found."));
		facility.update(form.getName().trim(), form.getType(), form.getLocation().trim());
		return facility;
	}

	@Transactional
	public void setActive(Long id, boolean active) {
		Facility facility = facilityRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Facility not found."));
		facility.setActive(active);
	}

	@Transactional
	public boolean deleteIfUnreferenced(Long id) {
		Facility facility = facilityRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Facility not found."));
		if (complaintRepository.countByFacility_Id(id) > 0) {
			facility.setActive(false);
			return false;
		}
		facilityRepository.delete(facility);
		return true;
	}

	@Transactional(readOnly = true)
	public Facility findActiveById(Long id) {
		return facilityRepository.findByIdAndActiveTrue(id)
				.orElseThrow(() -> new IllegalArgumentException("The selected facility is not available."));
	}

	@Transactional(readOnly = true)
	public Facility findById(Long id) {
		return facilityRepository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Facility not found."));
	}

	public static FacilityForm toForm(Facility facility) {
		FacilityForm form = new FacilityForm();
		form.setName(facility.getName());
		form.setType(facility.getType());
		form.setLocation(facility.getLocation());
		return form;
	}

	public FacilityType[] facilityTypes() {
		return FacilityType.values();
	}
}
