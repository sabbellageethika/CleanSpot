package com.cleanspot.controller;

import java.io.IOException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import java.util.stream.Collectors;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cleanspot.entity.Complaint;
import com.cleanspot.entity.ComplaintPriority;
import com.cleanspot.entity.ComplaintStatus;
import com.cleanspot.entity.Facility;
import com.cleanspot.entity.FacilityType;
import com.cleanspot.entity.StaffMember;
import com.cleanspot.entity.User;
import com.cleanspot.entity.UserRole;
import com.cleanspot.repository.UserRepository;
import com.cleanspot.service.ComplaintService;
import com.cleanspot.service.FeedbackService;
import com.cleanspot.service.FacilityService;
import com.cleanspot.service.StaffService;
import com.cleanspot.web.FacilityForm;
import com.cleanspot.web.MonthlyComplaintTrend;
import com.cleanspot.web.StaffForm;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminController {
	private final ComplaintService complaintService;
	private final FacilityService facilityService;
	private final FeedbackService feedbackService;
	private final UserRepository userRepository;
	private final StaffService staffService;

	public AdminController(ComplaintService complaintService, FacilityService facilityService,
			FeedbackService feedbackService, UserRepository userRepository, StaffService staffService) {
		this.complaintService = complaintService;
		this.facilityService = facilityService;
		this.feedbackService = feedbackService;
		this.userRepository = userRepository;
		this.staffService = staffService;
	}

	@GetMapping({"", "/", "/complaints"})
	public String dashboard(@RequestParam(required = false) String q,
			@RequestParam(required = false) ComplaintStatus status,
			@RequestParam(required = false) ComplaintPriority priority,
			@RequestParam(required = false) Long facilityId, Model model) {
		List<Complaint> allComplaints = complaintService.allComplaints();
		String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
		List<Complaint> filtered = allComplaints.stream()
				.filter(complaint -> status == null || complaint.getStatus() == status)
				.filter(complaint -> priority == null || complaint.getPriority() == priority)
				.filter(complaint -> facilityId == null || complaint.getFacility().getId().equals(facilityId))
				.filter(complaint -> query.isEmpty()
						|| complaint.getId().toString().contains(query)
						|| complaint.getTrackingCode().toLowerCase(Locale.ROOT).contains(query)
						|| complaint.getCitizen().getName().toLowerCase(Locale.ROOT).contains(query)
						|| complaint.getCitizen().getEmail().toLowerCase(Locale.ROOT).contains(query)
						|| complaint.getFacility().getName().toLowerCase(Locale.ROOT).contains(query)
						|| complaint.getDescription().toLowerCase(Locale.ROOT).contains(query))
				.collect(Collectors.toList());
		model.addAttribute("complaints", filtered);
		model.addAttribute("query", q == null ? "" : q);
		model.addAttribute("selectedStatus", status);
		model.addAttribute("selectedPriority", priority);
		model.addAttribute("selectedFacilityId", facilityId);
		model.addAttribute("totalCount", allComplaints.size());
		model.addAttribute("pendingCount", complaintService.countByStatus(ComplaintStatus.PENDING));
		model.addAttribute("assignedCount", complaintService.countByStatus(ComplaintStatus.ASSIGNED));
		model.addAttribute("inProgressCount", complaintService.countByStatus(ComplaintStatus.IN_PROGRESS));
		model.addAttribute("resolvedCount", complaintService.countByStatus(ComplaintStatus.RESOLVED));
		model.addAttribute("statuses", ComplaintStatus.values());
		model.addAttribute("citizenCount", feedbackService.citizenCount());
		model.addAttribute("facilityCount", facilityService.allFacilities().size());
		model.addAttribute("feedbackCount", feedbackService.allFeedback().size());
		model.addAttribute("priorities", ComplaintPriority.values());
		model.addAttribute("facilities", facilityService.allFacilities());
		model.addAttribute("monthlyTrend", monthlyTrend(allComplaints));
		return "admin/dashboard";
	}

	@GetMapping("/complaints/{id}")
	public String complaintDetail(@PathVariable Long id, Model model) {
		Complaint complaint = complaintService.findForAdmin(id);
		model.addAttribute("complaint", complaint);
		model.addAttribute("statuses", ComplaintStatus.values());
		model.addAttribute("staff", staffService.activeStaff());
		model.addAttribute("remarks", complaintService.remarksForComplaint(id));
		return "admin/complaint-detail";
	}

	@PostMapping("/complaints/{id}/status")
	public String updateComplaintStatus(@PathVariable Long id, @RequestParam ComplaintStatus status,
			RedirectAttributes redirectAttributes) {
		try {
			Complaint updated = complaintService.updateStatus(id, status);
			redirectAttributes.addFlashAttribute("successMessage",
					"Status updated for " + updated.getTrackingCode() + ".");
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/complaints/" + id;
	}

	@PostMapping("/complaints/{id}/remarks")
	public String addRemark(@PathVariable Long id, @RequestParam String message, Authentication authentication,
			RedirectAttributes redirectAttributes) {
		try {
			complaintService.addAdminRemark(id, authentication.getName(), message);
			redirectAttributes.addFlashAttribute("successMessage", "Admin remark added.");
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/complaints/" + id;
	}

	@GetMapping("/complaints/{id}/photo")
	public ResponseEntity<byte[]> complaintPhoto(@PathVariable Long id) {
		Complaint complaint = complaintService.findForAdmin(id);
		if (complaint.getPhotoData() == null) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(complaint.getPhotoContentType()))
				.cacheControl(CacheControl.noStore())
				.header("X-Content-Type-Options", "nosniff")
				.body(complaint.getPhotoData());
	}

	@GetMapping("/complaints/{id}/after-photo")
	public ResponseEntity<byte[]> afterPhoto(@PathVariable Long id) {
		Complaint complaint = complaintService.findForAdmin(id);
		if (complaint.getAfterPhotoData() == null) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(complaint.getAfterPhotoContentType()))
				.cacheControl(CacheControl.noStore())
				.header("X-Content-Type-Options", "nosniff")
				.body(complaint.getAfterPhotoData());
	}

	@GetMapping("/facilities")
	public String facilities(@RequestParam(required = false) String q,
			@RequestParam(required = false) FacilityType type, Model model) {
		String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
		List<com.cleanspot.web.FacilitySummary> summaries = facilityService.allSummaries().stream()
				.filter(summary -> type == null || summary.getFacility().getType() == type)
				.filter(summary -> query.isEmpty()
						|| summary.getFacility().getName().toLowerCase(Locale.ROOT).contains(query)
						|| summary.getFacility().getLocation().toLowerCase(Locale.ROOT).contains(query))
				.collect(Collectors.toList());
		model.addAttribute("facilities", summaries);
		model.addAttribute("query", q == null ? "" : q);
		model.addAttribute("facilityTypes", facilityService.facilityTypes());
		model.addAttribute("selectedType", type);
		return "admin/facilities";
	}

	@GetMapping("/facilities/new")
	public String newFacility(Model model) {
		model.addAttribute("facilityForm", new FacilityForm());
		model.addAttribute("facilityTypes", facilityService.facilityTypes());
		model.addAttribute("editing", false);
		return "admin/facility-form";
	}

	@PostMapping("/facilities")
	public String createFacility(@Valid @ModelAttribute("facilityForm") FacilityForm form,
			BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("facilityTypes", facilityService.facilityTypes());
			model.addAttribute("editing", false);
			return "admin/facility-form";
		}
		facilityService.create(form);
		redirectAttributes.addFlashAttribute("successMessage", "Facility added.");
		return "redirect:/admin/facilities";
	}

	@GetMapping("/facilities/{id}/edit")
	public String editFacility(@PathVariable Long id, Model model) {
		Facility facility = facilityService.findById(id);
		model.addAttribute("facilityForm", FacilityService.toForm(facility));
		model.addAttribute("facilityTypes", facilityService.facilityTypes());
		model.addAttribute("facilityId", id);
		model.addAttribute("editing", true);
		return "admin/facility-form";
	}

	@PostMapping("/facilities/{id}")
	public String updateFacility(@PathVariable Long id, @Valid @ModelAttribute("facilityForm") FacilityForm form,
			BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("facilityTypes", facilityService.facilityTypes());
			model.addAttribute("facilityId", id);
			model.addAttribute("editing", true);
			return "admin/facility-form";
		}
		facilityService.update(id, form);
		redirectAttributes.addFlashAttribute("successMessage", "Facility updated.");
		return "redirect:/admin/facilities";
	}

	@PostMapping("/facilities/{id}/active")
	public String setFacilityActive(@PathVariable Long id, @RequestParam boolean active,
			RedirectAttributes redirectAttributes) {
		facilityService.setActive(id, active);
		redirectAttributes.addFlashAttribute("successMessage", active ? "Facility reactivated." : "Facility deactivated.");
		return "redirect:/admin/facilities";
	}

	@PostMapping("/facilities/{id}/delete")
	public String deleteFacility(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		if (facilityService.deleteIfUnreferenced(id)) {
			redirectAttributes.addFlashAttribute("successMessage", "Facility deleted.");
		} else {
			redirectAttributes.addFlashAttribute("successMessage",
					"Facility has complaint history, so it was deactivated to preserve existing records.");
		}
		return "redirect:/admin/facilities";
	}

	@GetMapping("/staff")
	public String staff(Model model) {
		List<StaffMember> staff = staffService.allStaff();
		model.addAttribute("staff", staff);
		model.addAttribute("assignedCounts", staff.stream().collect(Collectors.toMap(
				StaffMember::getId, member -> complaintService.forStaff(member.getId()).stream()
						.filter(complaint -> complaint.getStatus() != ComplaintStatus.RESOLVED).count())));
		return "admin/staff";
	}

	@GetMapping("/staff/new")
	public String newStaff(Model model) {
		model.addAttribute("staffForm", new StaffForm());
		model.addAttribute("editing", false);
		return "admin/staff-form";
	}

	@PostMapping("/staff")
	public String createStaff(@Valid @ModelAttribute("staffForm") StaffForm form, BindingResult bindingResult,
			Model model, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("editing", false);
			return "admin/staff-form";
		}
		try {
			staffService.create(form);
		} catch (IllegalArgumentException ex) {
			bindingResult.rejectValue("name", "duplicate", ex.getMessage());
			model.addAttribute("editing", false);
			return "admin/staff-form";
		}
		redirectAttributes.addFlashAttribute("successMessage", "Cleaning staff member added.");
		return "redirect:/admin/staff";
	}

	@GetMapping("/staff/{id}/edit")
	public String editStaff(@PathVariable Long id, Model model) {
		model.addAttribute("staffForm", StaffService.toForm(staffService.findById(id)));
		model.addAttribute("staffId", id);
		model.addAttribute("editing", true);
		return "admin/staff-form";
	}

	@PostMapping("/staff/{id}")
	public String updateStaff(@PathVariable Long id, @Valid @ModelAttribute("staffForm") StaffForm form,
			BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("staffId", id);
			model.addAttribute("editing", true);
			return "admin/staff-form";
		}
		try {
			staffService.update(id, form);
		} catch (IllegalArgumentException ex) {
			bindingResult.rejectValue("name", "duplicate", ex.getMessage());
			model.addAttribute("staffId", id);
			model.addAttribute("editing", true);
			return "admin/staff-form";
		}
		redirectAttributes.addFlashAttribute("successMessage", "Staff details updated.");
		return "redirect:/admin/staff";
	}

	@PostMapping("/staff/{id}/active")
	public String setStaffActive(@PathVariable Long id, @RequestParam boolean active,
			RedirectAttributes redirectAttributes) {
		staffService.setActive(id, active);
		redirectAttributes.addFlashAttribute("successMessage",
				active ? "Staff member reactivated." : "Staff member deactivated.");
		return "redirect:/admin/staff";
	}

	@GetMapping("/staff/{id}/complaints")
	public String staffAssignments(@PathVariable Long id, Model model) {
		StaffMember staffMember = staffService.findById(id);
		model.addAttribute("staffMember", staffMember);
		model.addAttribute("complaints", complaintService.forStaff(id));
		return "admin/staff-complaints";
	}

	@PostMapping("/complaints/{id}/assign")
	public String assignStaff(@PathVariable Long id, @RequestParam Long staffId,
			RedirectAttributes redirectAttributes) {
		try {
			Complaint complaint = complaintService.assignStaff(id, staffId);
			redirectAttributes.addFlashAttribute("successMessage",
					"Assigned to " + complaint.getStaffMember().getName() + ".");
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/complaints/" + id;
	}

	@PostMapping("/complaints/{id}/resolve")
	public String resolveComplaint(@PathVariable Long id, @RequestParam(required = false) MultipartFile afterPhoto,
			RedirectAttributes redirectAttributes) {
		try {
			complaintService.resolve(id, afterPhoto);
		} catch (IOException ex) {
			redirectAttributes.addFlashAttribute("errorMessage",
					"The after-cleaning photograph could not be read. Try another image.");
			return "redirect:/admin/complaints/" + id;
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
			return "redirect:/admin/complaints/" + id;
		}
		redirectAttributes.addFlashAttribute("successMessage", "Complaint marked as resolved.");
		return "redirect:/admin/complaints/" + id;
	}

	@GetMapping("/citizens")
	public String citizens(@RequestParam(required = false) String q, Model model) {
		String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
		List<User> citizens = userRepository.findAllByRoleOrderByNameAsc(UserRole.CITIZEN).stream()
				.filter(citizen -> query.isEmpty()
						|| citizen.getName().toLowerCase(Locale.ROOT).contains(query)
						|| citizen.getEmail().toLowerCase(Locale.ROOT).contains(query))
				.collect(Collectors.toList());
		model.addAttribute("citizens", citizens);
		model.addAttribute("query", q == null ? "" : q);
		return "admin/citizens";
	}

	@GetMapping("/citizens/{id}")
	public String citizenDetail(@PathVariable Long id, Model model) {
		User citizen = userRepository.findById(id)
				.filter(user -> user.getRole() == UserRole.CITIZEN)
				.orElseThrow(() -> new IllegalArgumentException("Citizen not found."));
		model.addAttribute("citizen", citizen);
		model.addAttribute("complaints", complaintService.forCitizenId(id));
		model.addAttribute("feedback", feedbackService.forCitizen(citizen.getEmail()));
		return "admin/citizen-detail";
	}

	@GetMapping("/feedback")
	public String feedback(Model model) {
		model.addAttribute("feedback", feedbackService.allFeedback());
		return "admin/feedback";
	}

	@GetMapping("/reports")
	public String reports(Model model) {
		long total = complaintService.allComplaints().size();
		model.addAttribute("facilities", facilityService.allSummaries());
		model.addAttribute("monthlyTrend", monthlyTrend(complaintService.allComplaints()));
		model.addAttribute("totalCount", total);
		model.addAttribute("pendingCount", complaintService.countByStatus(ComplaintStatus.PENDING));
		model.addAttribute("assignedCount", complaintService.countByStatus(ComplaintStatus.ASSIGNED));
		model.addAttribute("inProgressCount", complaintService.countByStatus(ComplaintStatus.IN_PROGRESS));
		model.addAttribute("resolvedCount", complaintService.countByStatus(ComplaintStatus.RESOLVED));
		model.addAttribute("citizenCount", feedbackService.citizenCount());
		model.addAttribute("feedbackCount", feedbackService.allFeedback().size());
		model.addAttribute("pendingPercent", percentage(complaintService.countByStatus(ComplaintStatus.PENDING),
				total));
		model.addAttribute("assignedPercent", percentage(complaintService.countByStatus(ComplaintStatus.ASSIGNED),
				total));
		model.addAttribute("inProgressPercent", percentage(complaintService.countByStatus(ComplaintStatus.IN_PROGRESS),
				total));
		model.addAttribute("resolvedPercent", percentage(complaintService.countByStatus(ComplaintStatus.RESOLVED),
				total));
		model.addAttribute("repeatedProblems", facilityService.allSummaries().stream()
				.filter(summary -> summary.getComplaintCount() >= 3 || summary.isNeedsAttention())
				.collect(Collectors.toList()));
		return "admin/reports";
	}

	private List<MonthlyComplaintTrend> monthlyTrend(List<Complaint> complaints) {
		List<YearMonth> months = new ArrayList<>();
		YearMonth current = YearMonth.now();
		for (int offset = 5; offset >= 0; offset--) {
			months.add(current.minusMonths(offset));
		}
		List<long[]> counts = months.stream().map(month -> new long[] {
				complaints.stream().filter(complaint -> YearMonth.from(complaint.getCreatedAt()).equals(month)).count(),
				complaints.stream().filter(complaint -> complaint.getResolvedAt() != null
						&& YearMonth.from(complaint.getResolvedAt()).equals(month)).count()
		}).collect(Collectors.toList());
		long max = counts.stream().mapToLong(values -> Math.max(values[0], values[1])).max().orElse(0);
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);
		List<MonthlyComplaintTrend> trend = new ArrayList<>();
		for (int index = 0; index < months.size(); index++) {
			long complaintsCount = counts.get(index)[0];
			long resolvedCount = counts.get(index)[1];
			trend.add(new MonthlyComplaintTrend(months.get(index).format(formatter), complaintsCount, resolvedCount,
					barWidth(complaintsCount, max), barWidth(resolvedCount, max)));
		}
		return trend;
	}

	private int barWidth(long count, long max) {
		return max == 0 ? 0 : (int) Math.round(count * 100.0 / max);
	}

	private int percentage(long count, long total) {
		return total == 0 ? 0 : (int) Math.round(count * 100.0 / total);
	}
}
