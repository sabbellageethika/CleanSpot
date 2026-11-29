package com.cleanspot.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cleanspot.entity.FacilityType;
import com.cleanspot.service.FacilityService;

@Controller
public class FacilityController {
	private final FacilityService facilityService;

	public FacilityController(FacilityService facilityService) {
		this.facilityService = facilityService;
	}

	@GetMapping("/facilities")
	public String facilities(@RequestParam(required = false) String q,
			@RequestParam(required = false) FacilityType type, Model model) {
		model.addAttribute("facilities", facilityService.publicSummaries(q, type));
		model.addAttribute("facilityTypes", facilityService.facilityTypes());
		model.addAttribute("query", q == null ? "" : q);
		model.addAttribute("selectedType", type);
		return "facilities";
	}
}
