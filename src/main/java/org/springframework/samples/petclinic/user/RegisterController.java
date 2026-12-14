package org.springframework.samples.petclinic.user;

import java.util.Locale;

import jakarta.validation.Valid;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
class RegisterController {

	private final UserRepository users;

	private final PasswordEncoder passwordEncoder;

	RegisterController(UserRepository users, PasswordEncoder passwordEncoder) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	@InitBinder("registerForm")
	void bindRegisterForm(WebDataBinder binder) {
		binder.setAllowedFields("fullName", "email", "username", "password", "confirmPassword");
	}

	@GetMapping("/register")
	String showRegisterForm(Authentication auth, Model model) {
		if (isLoggedIn(auth)) {
			return "redirect:/";
		}
		model.addAttribute("registerForm", new RegisterForm());
		return "register";
	}

	@PostMapping("/register")
	String register(@Valid @ModelAttribute("registerForm") RegisterForm form, BindingResult errors,
			Authentication auth) {
		if (isLoggedIn(auth)) {
			return "redirect:/";
		}
		String username = form.getUsername() == null ? null : form.getUsername().trim();
		String email = form.getEmail() == null ? null : form.getEmail().trim().toLowerCase(Locale.ROOT);
		if (!errors.hasFieldErrors("username") && this.users.existsByUsernameIgnoreCase(username)) {
			errors.rejectValue("username", "registerUsernameTaken");
		}
		if (!errors.hasFieldErrors("email") && this.users.existsByEmailIgnoreCase(email)) {
			errors.rejectValue("email", "registerEmailTaken");
		}
		if (!errors.hasFieldErrors("confirmPassword") && !errors.hasFieldErrors("password")
				&& !form.getPassword().equals(form.getConfirmPassword())) {
			errors.rejectValue("confirmPassword", "registerPasswordMismatch");
		}
		if (errors.hasErrors()) {
			return "register";
		}

		User user = new User();
		user.setFullName(form.getFullName().trim());
		user.setEmail(email);
		user.setUsername(username);
		user.setPassword(this.passwordEncoder.encode(form.getPassword()));
		user.setRole(Role.STAFF);
		this.users.save(user);
		return "redirect:/login?registered";
	}

	private boolean isLoggedIn(Authentication auth) {
		return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
	}

}
