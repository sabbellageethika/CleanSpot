package com.cleanspot.service;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.cleanspot.entity.Complaint;
import com.cleanspot.entity.ComplaintPriority;
import com.cleanspot.entity.ComplaintStatus;
import com.cleanspot.entity.ComplaintRemark;
import com.cleanspot.entity.Facility;
import com.cleanspot.entity.StaffMember;
import com.cleanspot.entity.User;
import com.cleanspot.repository.ComplaintRepository;
import com.cleanspot.repository.ComplaintRemarkRepository;
import com.cleanspot.repository.StaffMemberRepository;
import com.cleanspot.repository.UserRepository;
import com.cleanspot.web.ComplaintForm;

@Service
public class ComplaintService {
	private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
	private final ComplaintRepository complaintRepository;
	private final UserRepository userRepository;
	private final FacilityService facilityService;
	private final StaffMemberRepository staffRepository;
	private final ComplaintRemarkRepository remarkRepository;

	public ComplaintService(ComplaintRepository complaintRepository, UserRepository userRepository,
			FacilityService facilityService, StaffMemberRepository staffRepository,
			ComplaintRemarkRepository remarkRepository) {
		this.complaintRepository = complaintRepository;
		this.userRepository = userRepository;
		this.facilityService = facilityService;
		this.staffRepository = staffRepository;
		this.remarkRepository = remarkRepository;
	}

	@Transactional
	public Complaint submit(String email, ComplaintForm form) throws IOException {
		User citizen = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new IllegalArgumentException("Account not found."));
		Facility facility = facilityService.findActiveById(form.getFacilityId());
		MultipartFile photo = form.getPhoto();
		byte[] photoData = null;
		String contentType = null;
		if (photo != null && !photo.isEmpty()) {
			if (photo.getSize() > MAX_PHOTO_BYTES) {
				throw new IllegalArgumentException("Photographs must be 5 MB or smaller.");
			}
			contentType = photo.getContentType();
			photoData = photo.getBytes();
			if (!isSupportedImage(photoData, contentType)) {
				throw new IllegalArgumentException("Upload a valid JPEG or PNG photograph.");
			}
		}
		Complaint complaint = complaintRepository.save(new Complaint(citizen, facility, form.getDescription().trim(),
				trimToNull(form.getLocationDetails()), form.getPriority() == null ? ComplaintPriority.MEDIUM : form.getPriority(),
				photoData, contentType == null ? null : contentType.toLowerCase(Locale.ROOT)));
		complaint.recordStatus(ComplaintStatus.PENDING);
		return complaint;
	}

	@Transactional(readOnly = true)
	public List<Complaint> forCitizen(String email) {
		User citizen = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new IllegalArgumentException("Account not found."));
		return complaintRepository.findByCitizen_IdOrderByCreatedAtDesc(citizen.getId());
	}

	@Transactional(readOnly = true)
	public Complaint findForCitizen(Long complaintId, String email) {
		User citizen = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new IllegalArgumentException("Account not found."));
		return complaintRepository.findByIdAndCitizen_Id(complaintId, citizen.getId())
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
	}

	@Transactional(readOnly = true)
	public List<Complaint> allComplaints() {
		return complaintRepository.findAllByOrderByCreatedAtDesc();
	}

	@Transactional
	public Complaint updateStatus(Long complaintId, ComplaintStatus status) {
		Complaint complaint = complaintRepository.findById(complaintId)
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
		if (status == null) {
			throw new IllegalArgumentException("Choose a valid complaint status.");
		}
		if (status == ComplaintStatus.ASSIGNED && complaint.getStaffMember() == null
				&& trimToNull(complaint.getAssignedStaff()) == null) {
			throw new IllegalArgumentException("Assign a cleaning staff member before marking this complaint as assigned.");
		}
		if (complaint.getStatus() != status) {
			complaint.recordStatus(status);
		}
		return complaint;
	}

	@Transactional
	public Complaint assignStaff(Long complaintId, String staffName) {
		String assignedStaff = trimToNull(staffName);
		if (assignedStaff == null || assignedStaff.length() > 120) {
			throw new IllegalArgumentException("Enter a staff name of up to 120 characters.");
		}
		Complaint complaint = complaintRepository.findById(complaintId)
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
		if (complaint.getStatus() == ComplaintStatus.RESOLVED) {
			throw new IllegalArgumentException("A resolved complaint cannot be reassigned.");
		}
		complaint.assignTo(assignedStaff);
		if (complaint.getStatus() == ComplaintStatus.PENDING) {
			complaint.recordStatus(ComplaintStatus.ASSIGNED);
		}
		return complaint;
	}

	@Transactional
	public Complaint assignStaff(Long complaintId, Long staffId) {
		StaffMember staff = staffRepository.findById(staffId)
				.filter(StaffMember::isActive)
				.orElseThrow(() -> new IllegalArgumentException("Select an active staff member."));
		Complaint complaint = complaintRepository.findById(complaintId)
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
		if (complaint.getStatus() == ComplaintStatus.RESOLVED) {
			throw new IllegalArgumentException("A resolved complaint cannot be reassigned.");
		}
		complaint.assignTo(staff);
		if (complaint.getStatus() == ComplaintStatus.PENDING) {
			complaint.recordStatus(ComplaintStatus.ASSIGNED);
		}
		return complaint;
	}

	@Transactional
	public ComplaintRemark addAdminRemark(Long complaintId, String adminEmail, String message) {
		String cleanedMessage = trimToNull(message);
		if (cleanedMessage == null || cleanedMessage.length() > 2000) {
			throw new IllegalArgumentException("Enter a remark of 1 to 2,000 characters.");
		}
		Complaint complaint = complaintRepository.findById(complaintId)
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
		User admin = userRepository.findByEmailIgnoreCase(adminEmail)
				.filter(user -> user.getRole() == com.cleanspot.entity.UserRole.ADMIN)
				.orElseThrow(() -> new IllegalArgumentException("Administrator account not found."));
		return remarkRepository.save(new ComplaintRemark(complaint, admin, cleanedMessage));
	}

	@Transactional(readOnly = true)
	public List<ComplaintRemark> remarksForComplaint(Long complaintId) {
		return remarkRepository.findByComplaint_IdOrderByCreatedAtAsc(complaintId);
	}

	@Transactional(readOnly = true)
	public List<Complaint> forCitizenId(Long citizenId) {
		if (!userRepository.existsById(citizenId)) {
			throw new IllegalArgumentException("Citizen not found.");
		}
		return complaintRepository.findByCitizen_IdOrderByCreatedAtDesc(citizenId);
	}

	@Transactional(readOnly = true)
	public List<Complaint> forStaff(Long staffId) {
		return complaintRepository.findByStaffMember_IdOrderByCreatedAtDesc(staffId);
	}

	@Transactional
	public Complaint resolve(Long complaintId, MultipartFile afterPhoto) throws IOException {
		Complaint complaint = complaintRepository.findById(complaintId)
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
		if (afterPhoto != null && !afterPhoto.isEmpty()) {
			if (afterPhoto.getSize() > MAX_PHOTO_BYTES) {
				throw new IllegalArgumentException("Photographs must be 5 MB or smaller.");
			}
			String contentType = afterPhoto.getContentType();
			byte[] data = afterPhoto.getBytes();
			if (!isSupportedImage(data, contentType)) {
				throw new IllegalArgumentException("Upload a valid JPEG or PNG after-cleaning photograph.");
			}
			complaint.setAfterPhoto(data, contentType.toLowerCase(Locale.ROOT));
		}
		if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
			complaint.recordStatus(ComplaintStatus.RESOLVED);
		}
		return complaint;
	}

	@Transactional(readOnly = true)
	public Complaint findForAdmin(Long complaintId) {
		return complaintRepository.findById(complaintId)
				.orElseThrow(() -> new IllegalArgumentException("Complaint not found."));
	}

	public long totalForCitizen(Long userId) {
		return complaintRepository.countByCitizen_Id(userId);
	}

	public long countForCitizen(Long userId, ComplaintStatus status) {
		return complaintRepository.countByCitizen_IdAndStatus(userId, status);
	}

	public long countByStatus(ComplaintStatus status) {
		return complaintRepository.countByStatus(status);
	}

	private boolean isSupportedImage(byte[] data, String contentType) {
		if (contentType == null) {
			return false;
		}
		boolean png = "image/png".equalsIgnoreCase(contentType) && data.length >= 8
				&& data[0] == (byte) 0x89 && data[1] == 0x50 && data[2] == 0x4e && data[3] == 0x47
				&& data[4] == 0x0d && data[5] == 0x0a && data[6] == 0x1a && data[7] == 0x0a;
		boolean jpeg = "image/jpeg".equalsIgnoreCase(contentType) && data.length >= 3
				&& data[0] == (byte) 0xff && data[1] == (byte) 0xd8 && data[2] == (byte) 0xff;
		return png || jpeg;
	}

	private String trimToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
