package com.cleanspot.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.cleanspot.repository.ComplaintRepository;
import com.cleanspot.repository.FacilityRepository;
import com.cleanspot.service.FacilityService;

@Controller
public class HomeController {
	private final FacilityService facilityService;
	private final ComplaintRepository complaintRepository;
	private final FacilityRepository facilityRepository;

	public HomeController(FacilityService facilityService, ComplaintRepository complaintRepository,
			FacilityRepository facilityRepository) {
		this.facilityService = facilityService;
		this.complaintRepository = complaintRepository;
		this.facilityRepository = facilityRepository;
	}

	@GetMapping("/")
	public String home(Model model) {
		model.addAttribute("facilities", facilityService.publicSummaries(null, null).stream().limit(4).toList());
		model.addAttribute("facilityCount", facilityRepository.countByActiveTrue());
		model.addAttribute("complaintCount", complaintRepository.count());
		return "index";
	}
}
