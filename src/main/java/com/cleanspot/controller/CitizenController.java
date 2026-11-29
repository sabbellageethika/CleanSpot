package com.cleanspot.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cleanspot.entity.Complaint;
import com.cleanspot.entity.ComplaintPriority;
import com.cleanspot.entity.ComplaintStatus;
import com.cleanspot.entity.User;
import com.cleanspot.repository.UserRepository;
import com.cleanspot.service.ComplaintService;
import com.cleanspot.service.FeedbackService;
import com.cleanspot.service.FacilityService;
import com.cleanspot.web.ComplaintForm;
import com.cleanspot.web.FeedbackForm;

import jakarta.validation.Valid;

@Controller
public class CitizenController {
	private final ComplaintService complaintService;
	private final FacilityService facilityService;
	private final FeedbackService feedbackService;
	private final UserRepository userRepository;

	public CitizenController(ComplaintService complaintService, FacilityService facilityService,
			FeedbackService feedbackService, UserRepository userRepository) {
		this.complaintService = complaintService;
		this.facilityService = facilityService;
		this.feedbackService = feedbackService;
		this.userRepository = userRepository;
	}

	@GetMapping("/dashboard")
	public String dashboard(Authentication authentication, Model model) {
		User citizen = userRepository.findByEmailIgnoreCase(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Signed-in account was not found."));
		List<Complaint> complaints = complaintService.forCitizen(authentication.getName());
		model.addAttribute("citizenName", citizen.getName());
		model.addAttribute("complaints", complaints);
		model.addAttribute("totalCount", complaintService.totalForCitizen(citizen.getId()));
		model.addAttribute("pendingCount", complaintService.countForCitizen(citizen.getId(), ComplaintStatus.PENDING));
		model.addAttribute("assignedCount", complaintService.countForCitizen(citizen.getId(), ComplaintStatus.ASSIGNED));
		model.addAttribute("inProgressCount", complaintService.countForCitizen(citizen.getId(), ComplaintStatus.IN_PROGRESS));
		model.addAttribute("resolvedCount", complaintService.countForCitizen(citizen.getId(), ComplaintStatus.RESOLVED));
		return "citizen/dashboard";
	}

	@GetMapping("/complaints/new")
	public String complaintForm(Model model) {
		model.addAttribute("complaintForm", new ComplaintForm());
		model.addAttribute("facilities", facilityService.activeFacilities());
		model.addAttribute("facilityTypes", facilityService.facilityTypes());
		model.addAttribute("priorities", ComplaintPriority.values());
		return "citizen/complaint-form";
	}

	@PostMapping("/complaints")
	public String submitComplaint(@Valid @ModelAttribute("complaintForm") ComplaintForm form,
			BindingResult bindingResult, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("facilities", facilityService.activeFacilities());
			model.addAttribute("facilityTypes", facilityService.facilityTypes());
			model.addAttribute("priorities", ComplaintPriority.values());
			return "citizen/complaint-form";
		}
		try {
			Complaint complaint = complaintService.submit(authentication.getName(), form);
			redirectAttributes.addFlashAttribute("successMessage",
					"Complaint submitted. Your tracking ID is " + complaint.getTrackingCode() + ".");
			return "redirect:/complaints/" + complaint.getId();
		} catch (IllegalArgumentException | IOException ex) {
			bindingResult.reject("submission", ex.getMessage());
			model.addAttribute("facilities", facilityService.activeFacilities());
			model.addAttribute("facilityTypes", facilityService.facilityTypes());
			model.addAttribute("priorities", ComplaintPriority.values());
			return "citizen/complaint-form";
		}
	}

	@GetMapping("/complaints/{id}")
	public String complaintDetail(@PathVariable Long id, Authentication authentication, Model model) {
		Complaint complaint = complaintService.findForCitizen(id, authentication.getName());
		model.addAttribute("complaint", complaint);
		model.addAttribute("feedbackAvailable", complaint.getStatus() == ComplaintStatus.RESOLVED
				&& !feedbackService.hasFeedback(id));
		return "citizen/complaint-detail";
	}

	@GetMapping("/complaints/{id}/photo")
	public ResponseEntity<byte[]> complaintPhoto(@PathVariable Long id, Authentication authentication) {
		Complaint complaint = complaintService.findForCitizen(id, authentication.getName());
		return photoResponse(complaint);
	}

	@GetMapping("/complaints/{id}/after-photo")
	public ResponseEntity<byte[]> afterCleaningPhoto(@PathVariable Long id, Authentication authentication) {
		Complaint complaint = complaintService.findForCitizen(id, authentication.getName());
		byte[] data = complaint.getAfterPhotoData();
		if (data == null) {
			return ResponseEntity.notFound().build();
		}
		return imageResponse(data, complaint.getAfterPhotoContentType());
	}

	@GetMapping("/complaints")
	public String complaintHistory() {
		return "redirect:/dashboard#report-history";
	}

	@GetMapping("/feedback")
	public String feedbackHistory(Authentication authentication, Model model) {
		model.addAttribute("feedback", feedbackService.forCitizen(authentication.getName()));
		return "citizen/feedback";
	}

	@GetMapping("/complaints/{id}/feedback")
	public String feedbackForm(@PathVariable Long id, Authentication authentication, Model model) {
		Complaint complaint = complaintService.findForCitizen(id, authentication.getName());
		if (complaint.getStatus() != ComplaintStatus.RESOLVED || feedbackService.hasFeedback(id)) {
			return "redirect:/complaints/" + id;
		}
		model.addAttribute("complaint", complaint);
		model.addAttribute("feedbackForm", new FeedbackForm());
		return "citizen/feedback-form";
	}

	@PostMapping("/complaints/{id}/feedback")
	public String submitFeedback(@PathVariable Long id,
			@Valid @ModelAttribute("feedbackForm") FeedbackForm form,
			BindingResult bindingResult, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
		Complaint complaint = complaintService.findForCitizen(id, authentication.getName());
		if (bindingResult.hasErrors()) {
			model.addAttribute("complaint", complaint);
			return "citizen/feedback-form";
		}
		try {
			feedbackService.submit(authentication.getName(), id, form);
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
			return "redirect:/complaints/" + id;
		}
		redirectAttributes.addFlashAttribute("successMessage", "Thank you for sharing your facility rating.");
		return "redirect:/complaints/" + id;
	}

	private ResponseEntity<byte[]> photoResponse(Complaint complaint) {
		byte[] data = complaint.getPhotoData();
		if (data == null) {
			return ResponseEntity.notFound().build();
		}
		return imageResponse(data, complaint.getPhotoContentType());
	}

	private ResponseEntity<byte[]> imageResponse(byte[] data, String contentType) {
		MediaType mediaType = MediaType.parseMediaType(contentType);
		return ResponseEntity.ok()
				.contentType(mediaType)
				.cacheControl(CacheControl.noStore())
				.header("X-Content-Type-Options", "nosniff")
				.body(data);
	}
}
