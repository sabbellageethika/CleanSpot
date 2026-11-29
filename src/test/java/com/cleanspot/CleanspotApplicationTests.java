package com.cleanspot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.ResultSet;
import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.cleanspot.entity.Complaint;
import com.cleanspot.entity.ComplaintStatus;
import com.cleanspot.entity.Facility;
import com.cleanspot.entity.FacilityType;
import com.cleanspot.entity.User;
import com.cleanspot.entity.UserRole;
import com.cleanspot.repository.ComplaintRepository;
import com.cleanspot.repository.ComplaintRemarkRepository;
import com.cleanspot.repository.FacilityFeedbackRepository;
import com.cleanspot.repository.FacilityRepository;
import com.cleanspot.repository.StaffMemberRepository;
import com.cleanspot.repository.UserRepository;
import com.cleanspot.config.AdminInitializer;
import com.cleanspot.config.FacilityInitializer;
import com.cleanspot.service.ComplaintService;
import com.cleanspot.service.FeedbackService;
import com.cleanspot.service.FacilityService;
import com.cleanspot.service.RegistrationService;
import com.cleanspot.service.StaffService;
import com.cleanspot.web.ComplaintForm;
import com.cleanspot.web.FeedbackForm;
import com.cleanspot.web.FacilityForm;
import com.cleanspot.web.RegistrationForm;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@AutoConfigureMockMvc
@SpringBootTest
class CleanspotApplicationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private RegistrationService registrationService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private FacilityService facilityService;

	@Autowired
	private ComplaintService complaintService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private FacilityRepository facilityRepository;

	@Autowired
	private ComplaintRepository complaintRepository;

	@Autowired
	private ComplaintRemarkRepository complaintRemarkRepository;

	@Autowired
	private StaffMemberRepository staffMemberRepository;

	@Autowired
	private FacilityFeedbackRepository feedbackRepository;

	@Autowired
	private FeedbackService feedbackService;

	@Autowired
	private StaffService staffService;

	@Autowired
	private FacilityInitializer facilityInitializer;

	@Autowired
	private DataSource dataSource;

	@AfterEach
	void cleanDatabase() {
		complaintRemarkRepository.deleteAll();
		complaintRepository.deleteAll();
		staffMemberRepository.deleteAll();
		facilityRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void contextLoads() {
		assertThat(registrationService).isNotNull();
	}

	@Test
	void adminProvisioningHashesPasswordAndNeverChangesCitizenOrExistingAdminAccounts() {
		RegistrationForm citizenForm = new RegistrationForm();
		citizenForm.setName("Existing Citizen");
		citizenForm.setEmail("existing-citizen@example.com");
		citizenForm.setPassword("strong-test-password");
		User citizen = registrationService.register(citizenForm);
		String citizenPasswordHash = citizen.getPasswordHash();

		AdminInitializer citizenCollision = new AdminInitializer(userRepository, passwordEncoder,
				citizen.getEmail(), "secure-admin-password-123");
		assertThatThrownBy(() -> citizenCollision.run(new DefaultApplicationArguments(new String[0])))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("already registered as a citizen");
		assertThat(userRepository.findByEmailIgnoreCase(citizen.getEmail()))
				.get().extracting(User::getRole).isEqualTo(UserRole.CITIZEN);
		assertThat(userRepository.findByEmailIgnoreCase(citizen.getEmail()))
				.get().extracting(User::getPasswordHash).isEqualTo(citizenPasswordHash);

		AdminInitializer provisioner = new AdminInitializer(userRepository, passwordEncoder,
				"admin@cleanspot.local", "secure-admin-password-123");
		provisioner.run(new DefaultApplicationArguments(new String[0]));
		User admin = userRepository.findByEmailIgnoreCase("admin@cleanspot.local").orElseThrow();
		assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
		assertThat(admin.getPasswordHash()).isNotEqualTo("secure-admin-password-123");
		assertThat(passwordEncoder.matches("secure-admin-password-123", admin.getPasswordHash())).isTrue();

		new AdminInitializer(userRepository, passwordEncoder, "admin@cleanspot.local",
				"a-different-secure-password").run(new DefaultApplicationArguments(new String[0]));
		assertThat(userRepository.findByEmailIgnoreCase("admin@cleanspot.local"))
				.get().extracting(User::getPasswordHash).isEqualTo(admin.getPasswordHash());
		assertThat(userRepository.countByRole(UserRole.ADMIN)).isEqualTo(1);
	}

	@Test
	void publicPagesRenderAndDashboardsRequireAuthentication() throws Exception {
		FacilityForm facilityForm = new FacilityForm();
		facilityForm.setName("Riverside Park");
		facilityForm.setType(FacilityType.PARK);
		facilityForm.setLocation("North district");
		facilityService.create(facilityForm);

		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Riverside Park")));
		mockMvc.perform(get("/login")).andExpect(status().isOk());
		mockMvc.perform(get("/register")).andExpect(status().isOk());
		mockMvc.perform(get("/facilities")).andExpect(status().isOk());
		mockMvc.perform(get("/dashboard"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/admin"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void citizenCanRegisterSignInAndSubmitComplaintThroughWebForms() throws Exception {
		FacilityForm facilityForm = new FacilityForm();
		facilityForm.setName("Central Bus Stand");
		facilityForm.setType(FacilityType.BUS_STAND);
		facilityForm.setLocation("Central district");
		Facility facility = facilityService.create(facilityForm);

		mockMvc.perform(post("/register").with(csrf())
						.param("name", "Web Citizen")
						.param("email", "web-citizen@example.com")
						.param("password", "strong-test-password"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
						.param("username", "web-citizen@example.com")
						.param("password", "strong-test-password"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/dashboard"))
				.andReturn().getRequest().getSession(false);
		assertThat(session).isNotNull();
		mockMvc.perform(get("/complaints/new").session(session)).andExpect(status().isOk());

		mockMvc.perform(multipart("/complaints").session(session).with(csrf())
						.param("facilityId", facility.getId().toString())
						.param("description", "Bins need emptying near the main entrance."))
				.andExpect(status().is3xxRedirection())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.redirectedUrlPattern("/complaints/*"));
		mockMvc.perform(get("/dashboard").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Central Bus Stand")));
		mockMvc.perform(get("/admin").session(session)).andExpect(status().isForbidden());
		Complaint persistedComplaint = complaintService.forCitizen("web-citizen@example.com").get(0);
		mockMvc.perform(get("/complaints/{id}", persistedComplaint.getId()).session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Bins need emptying near the main entrance.")));
		mockMvc.perform(get("/feedback").session(session)).andExpect(status().isOk());
		mockMvc.perform(get("/facilities").session(session)).andExpect(status().isOk());
	}

	@Test
	void registrationHashesPasswordAndComplaintWorkflowPersistsStatus() throws Exception {
		RegistrationForm registration = new RegistrationForm();
		registration.setName("Test Citizen");
		registration.setEmail("Citizen@Example.com");
		registration.setPassword("strong-test-password");
		User citizen = registrationService.register(registration);

		assertThat(citizen.getEmail()).isEqualTo("citizen@example.com");
		assertThat(citizen.getPasswordHash()).isNotEqualTo(registration.getPassword());

		FacilityForm facilityForm = new FacilityForm();
		facilityForm.setName("Riverside Park");
		facilityForm.setType(FacilityType.PARK);
		facilityForm.setLocation("North district");
		Facility facility = facilityService.create(facilityForm);

		ComplaintForm complaintForm = new ComplaintForm();
		complaintForm.setFacilityId(facility.getId());
		complaintForm.setDescription("Overflowing waste bin near the entrance.");
		Complaint complaint = complaintService.submit(citizen.getEmail(), complaintForm);

		assertThat(complaint.getTrackingCode()).startsWith("CS-");
		assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.PENDING);
		assertThat(complaintService.totalForCitizen(citizen.getId())).isEqualTo(1);

		complaintService.updateStatus(complaint.getId(), ComplaintStatus.IN_PROGRESS);
		assertThat(complaintRepository.findById(complaint.getId()))
				.get().extracting(Complaint::getStatus).isEqualTo(ComplaintStatus.IN_PROGRESS);

		mockMvc.perform(post("/admin/complaints/{id}/status", complaint.getId())
						.with(user("test-admin").roles("ADMIN"))
						.with(csrf())
						.param("status", "RESOLVED"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/complaints/" + complaint.getId()));
		assertThat(complaintRepository.findById(complaint.getId()))
				.get().extracting(Complaint::getStatus).isEqualTo(ComplaintStatus.RESOLVED);
		mockMvc.perform(get("/complaints/{id}/feedback", complaint.getId())
						.with(user(citizen.getEmail()).roles("CITIZEN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin").with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/complaints/{id}", complaint.getId())
						.with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/facilities").with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/facilities/new").with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/facilities/{id}/edit", facility.getId())
						.with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/citizens").with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/feedback").with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/admin/reports").with(user("test-admin").roles("ADMIN")))
				.andExpect(status().isOk());
	}

	@Test
	void facilityTypeColumnUsesVarcharAndSampleFacilitiesAreSeededOnlyWhenEmpty() throws Exception {
		try (Connection connection = dataSource.getConnection();
				ResultSet columns = connection.getMetaData().getColumns(
						connection.getCatalog(), null, "facilities", "type")) {
			assertThat(columns.next()).isTrue();
				assertThat(columns.getString("TYPE_NAME").toUpperCase(java.util.Locale.ROOT))
						.isIn("VARCHAR", "CHARACTER VARYING");
			assertThat(columns.getInt("COLUMN_SIZE")).isGreaterThanOrEqualTo(30);
		}
		try (Connection connection = dataSource.getConnection();
				ResultSet columns = connection.getMetaData().getColumns(
						connection.getCatalog(), null, "complaints", "status")) {
			assertThat(columns.next()).isTrue();
			assertThat(columns.getString("TYPE_NAME").toUpperCase(java.util.Locale.ROOT))
					.isIn("VARCHAR", "CHARACTER VARYING");
			assertThat(columns.getInt("COLUMN_SIZE")).isGreaterThanOrEqualTo(20);
		}

		facilityRepository.deleteAll();
		facilityInitializer.run(new DefaultApplicationArguments(new String[0]));
		assertThat(facilityRepository.count()).isEqualTo(5);
		assertThat(facilityRepository.findAll()).extracting(Facility::getName)
				.contains("Public Toilet - Railway Station", "Public Park - Gandhi Park",
						"Public Toilet - Bus Stand", "Community Hall - Main Area",
						"Public Toilet - Government Hospital");
		assertThat(facilityRepository.findAll()).extracting(Facility::getType)
				.contains(FacilityType.PUBLIC_TOILET, FacilityType.PARK, FacilityType.COMMUNITY_HALL);

		facilityInitializer.run(new DefaultApplicationArguments(new String[0]));
		assertThat(facilityRepository.count()).isEqualTo(5);
	}

	@Test
	void everyFacilityCategoryPersistsThroughTheStringColumn() {
		for (FacilityType type : FacilityType.values()) {
			facilityRepository.save(new Facility(type.name(), type, "Test location"));
		}

		assertThat(facilityRepository.findAll()).extracting(Facility::getType)
				.containsExactlyInAnyOrder(FacilityType.values());
	}

	@Test
	void adminManagementPagesRenderAndStaffAndRemarksPersist() throws Exception {
		RegistrationForm registration = new RegistrationForm();
		registration.setName("Managed Citizen");
		registration.setEmail("managed-citizen@example.com");
		registration.setPassword("strong-test-password");
		User citizen = registrationService.register(registration);
		User admin = userRepository.save(new User("Dashboard Admin", "dashboard-admin@example.com",
				"unused-test-hash", com.cleanspot.entity.UserRole.ADMIN));

		FacilityForm facilityForm = new FacilityForm();
		facilityForm.setName("Eastside Park");
		facilityForm.setType(FacilityType.PARK);
		facilityForm.setLocation("Eastside");
		Facility facility = facilityService.create(facilityForm);
		ComplaintForm complaintForm = new ComplaintForm();
		complaintForm.setFacilityId(facility.getId());
		complaintForm.setDescription("The park bins are overflowing.");
		Complaint complaint = complaintService.submit(citizen.getEmail(), complaintForm);

		mockMvc.perform(get("/admin/staff/new").with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(post("/admin/staff").with(user(admin.getEmail()).roles("ADMIN")).with(csrf())
						.param("name", "Jordan Lee")
						.param("contactDetails", "jordan@example.com"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/staff"));
		Long staffId = staffService.activeStaff().get(0).getId();
		mockMvc.perform(get("/admin/staff").with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Jordan Lee")));
		mockMvc.perform(get("/admin/staff/{id}/edit", staffId).with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk());

		mockMvc.perform(post("/admin/complaints/{id}/assign", complaint.getId())
						.with(user(admin.getEmail()).roles("ADMIN")).with(csrf())
						.param("staffId", staffId.toString()))
				.andExpect(status().is3xxRedirection());
		assertThat(complaintService.findForAdmin(complaint.getId()).getStaffMember().getId()).isEqualTo(staffId);
		assertThat(complaintService.countByStatus(ComplaintStatus.ASSIGNED)).isEqualTo(1);
		mockMvc.perform(get("/admin/staff/{id}/complaints", staffId)
						.with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(complaint.getTrackingCode())));

		mockMvc.perform(post("/admin/complaints/{id}/remarks", complaint.getId())
						.with(user(admin.getEmail()).roles("ADMIN")).with(csrf())
						.param("message", "Cleaning team scheduled for tomorrow."))
				.andExpect(status().is3xxRedirection());
		assertThat(complaintRemarkRepository.count()).isEqualTo(1);

		complaintService.resolve(complaint.getId(), null);
		FeedbackForm feedback = new FeedbackForm();
		feedback.setRating(4);
		feedback.setComments("The area looks much better.");
		feedbackService.submit(citizen.getEmail(), complaint.getId(), feedback);

		mockMvc.perform(get("/admin/citizens").param("q", "managed-citizen")
						.with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(citizen.getEmail())));
		mockMvc.perform(get("/admin/citizens/{id}", citizen.getId())
						.with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Complaint history")));
		mockMvc.perform(get("/admin/feedback").with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("The area looks much better.")));
		mockMvc.perform(get("/admin/reports").with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Six-month complaint trend")));
		mockMvc.perform(get("/admin/complaints").param("q", complaint.getTrackingCode())
						.param("facilityId", facility.getId().toString())
						.with(user(admin.getEmail()).roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(complaint.getTrackingCode())));
	}

	@Test
	void complaintAssignmentResolutionFeedbackAndOwnershipArePersisted() throws Exception {
		RegistrationForm registration = new RegistrationForm();
		registration.setName("Report Owner");
		registration.setEmail("owner@example.com");
		registration.setPassword("strong-test-password");
		User owner = registrationService.register(registration);

		RegistrationForm otherRegistration = new RegistrationForm();
		otherRegistration.setName("Other Citizen");
		otherRegistration.setEmail("other@example.com");
		otherRegistration.setPassword("strong-test-password");
		registrationService.register(otherRegistration);

		FacilityForm facilityForm = new FacilityForm();
		facilityForm.setName("Community Hall");
		facilityForm.setType(FacilityType.COMMUNITY_HALL);
		facilityForm.setLocation("Main Area");
		Facility facility = facilityService.create(facilityForm);

		ComplaintForm form = new ComplaintForm();
		form.setFacilityId(facility.getId());
		form.setDescription("The entry needs cleaning.");
		form.setLocationDetails("Near the front door");
		form.setPriority(com.cleanspot.entity.ComplaintPriority.HIGH);
		Complaint complaint = complaintService.submit(owner.getEmail(), form);
		assertThat(complaint.getTrackingCode()).startsWith("CS-");
		assertThat(facilityService.publicSummaries("Main Area", FacilityType.COMMUNITY_HALL)
				.get(0).getCleanlinessScore()).isEqualTo(88);

		complaintService.assignStaff(complaint.getId(), "Team A");
		assertThat(complaintService.countByStatus(ComplaintStatus.ASSIGNED)).isEqualTo(1);
		assertThat(complaintService.findForAdmin(complaint.getId()).getAssignedStaff()).isEqualTo("Team A");
		complaintService.updateStatus(complaint.getId(), ComplaintStatus.IN_PROGRESS);
		complaintService.resolve(complaint.getId(), null);

		FeedbackForm feedback = new FeedbackForm();
		feedback.setRating(1);
		feedback.setComments("The area still needed attention.");
		feedbackService.submit(owner.getEmail(), complaint.getId(), feedback);
		assertThat(feedbackRepository.count()).isEqualTo(1);
		assertThat(facilityService.publicSummaries("Main Area", FacilityType.COMMUNITY_HALL)
				.get(0).getCleanlinessScore()).isEqualTo(94);
		assertThat(complaintService.findForAdmin(complaint.getId()).getStatusHistory()).hasSize(4);

		mockMvc.perform(get("/complaints/{id}", complaint.getId())
						.with(user("other@example.com").roles("CITIZEN")))
				.andExpect(status().isNotFound());
	}
}
