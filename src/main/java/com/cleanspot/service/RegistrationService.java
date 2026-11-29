package com.cleanspot.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleanspot.entity.User;
import com.cleanspot.entity.UserRole;
import com.cleanspot.repository.UserRepository;
import com.cleanspot.web.RegistrationForm;

@Service
public class RegistrationService {
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public User register(RegistrationForm form) {
		String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new IllegalArgumentException("An account with that email already exists.");
		}
		User user = new User(form.getName().trim(), email, passwordEncoder.encode(form.getPassword()), UserRole.CITIZEN);
		return userRepository.save(user);
	}
}
