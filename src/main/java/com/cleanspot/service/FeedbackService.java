package com.cleanspot.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleanspot.entity.Complaint;
import com.cleanspot.entity.ComplaintStatus;
import com.cleanspot.entity.FacilityFeedback;
import com.cleanspot.repository.FacilityFeedbackRepository;
import com.cleanspot.repository.UserRepository;
import com.cleanspot.entity.UserRole;
import com.cleanspot.web.FeedbackForm;

@Service
public class FeedbackService {
	private final FacilityFeedbackRepository feedbackRepository;
	private final ComplaintService complaintService;
	private final UserRepository userRepository;

	public FeedbackService(FacilityFeedbackRepository feedbackRepository, ComplaintService complaintService,
			UserRepository userRepository) {
		this.feedbackRepository = feedbackRepository;
		this.complaintService = complaintService;
		this.userRepository = userRepository;
	}

	@Transactional
	public FacilityFeedback submit(String email, Long complaintId, FeedbackForm form) {
		if (form.getRating() < 1 || form.getRating() > 5) {
			throw new IllegalArgumentException("Choose a rating from 1 to 5.");
		}
		Complaint complaint = complaintService.findForCitizen(complaintId, email);
		if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
			throw new IllegalArgumentException("Feedback is available after a complaint is resolved.");
		}
		if (feedbackRepository.existsByComplaint_Id(complaintId)) {
			throw new IllegalArgumentException("Feedback has already been submitted for this complaint.");
		}
		String comments = form.getComments() == null || form.getComments().isBlank()
				? null
				: form.getComments().trim();
		return feedbackRepository.save(new FacilityFeedback(complaint, form.getRating(), comments));
	}

	@Transactional(readOnly = true)
	public boolean hasFeedback(Long complaintId) {
		return feedbackRepository.existsByComplaint_Id(complaintId);
	}

	@Transactional(readOnly = true)
	public List<FacilityFeedback> forCitizen(String email) {
		Long citizenId = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new IllegalArgumentException("Account not found."))
				.getId();
		return feedbackRepository.findByComplaint_Citizen_IdOrderBySubmittedAtDesc(citizenId);
	}

	@Transactional(readOnly = true)
	public List<FacilityFeedback> allFeedback() {
		return feedbackRepository.findAllByOrderBySubmittedAtDesc();
	}

	@Transactional(readOnly = true)
	public long citizenCount() {
		return userRepository.countByRole(UserRole.CITIZEN);
	}
}
