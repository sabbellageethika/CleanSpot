package com.cleanspot.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cleanspot.service.RegistrationService;
import com.cleanspot.web.RegistrationForm;

import jakarta.validation.Valid;

@Controller
public class AuthController {
	private final RegistrationService registrationService;

	public AuthController(RegistrationService registrationService) {
		this.registrationService = registrationService;
	}

	@GetMapping("/login")
	public String login() {
		return "login";
	}

	@GetMapping("/register")
	public String registerForm(Model model) {
		model.addAttribute("registrationForm", new RegistrationForm());
		return "register";
	}

	@PostMapping("/register")
	public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
			BindingResult bindingResult, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			return "register";
		}
		try {
			registrationService.register(form);
		} catch (IllegalArgumentException ex) {
			bindingResult.rejectValue("email", "duplicate", ex.getMessage());
			return "register";
		}
		redirectAttributes.addFlashAttribute("successMessage", "Your account is ready. Please sign in.");
		return "redirect:/login";
	}
}
