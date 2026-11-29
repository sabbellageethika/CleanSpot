package com.cleanspot.config;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.cleanspot.entity.User;
import com.cleanspot.entity.UserRole;
import com.cleanspot.repository.UserRepository;

@Component
public class AdminInitializer implements ApplicationRunner {
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String email;
	private final String password;

	public AdminInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
			@Value("${cleanspot.admin.email:}") String email,
			@Value("${cleanspot.admin.password:}") String password) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.email = email.trim();
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (email.isBlank() && password.isBlank()) {
			return;
		}
		if (email.isBlank() || password.isBlank()) {
			throw new IllegalStateException("Configure both cleanspot.admin.email and cleanspot.admin.password.");
		}
		if (password.length() < 12) {
			throw new IllegalStateException("The configured admin password must be at least 12 characters.");
		}
		String normalizedEmail = email.toLowerCase(Locale.ROOT);
		userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresentOrElse(user -> {
			if (user.getRole() != UserRole.ADMIN) {
				throw new IllegalStateException("The configured admin email is already registered as a citizen.");
			}
		}, () -> {
			if (userRepository.countByRole(UserRole.ADMIN) > 0) {
				throw new IllegalStateException("An administrator already exists; provisioning will not create another account.");
			}
			userRepository.save(
					new User("CleanSpot Administrator", normalizedEmail, passwordEncoder.encode(password), UserRole.ADMIN));
		});
	}
}
