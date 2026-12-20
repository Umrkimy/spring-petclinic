package org.springframework.samples.petclinic.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterForm {

	@NotBlank(message = "{registerRequired}")
	@Size(max = 100, message = "{registerTooLong}")
	private String fullName;

	@NotBlank(message = "{registerRequired}")
	@Email(message = "{registerEmailInvalid}")
	@Size(max = 100, message = "{registerTooLong}")
	private String email;

	@NotBlank(message = "{registerRequired}")
	@Pattern(regexp = "^$|[A-Za-z0-9._-]{3,50}", message = "{registerUsernameInvalid}")
	private String username;

	@NotBlank(message = "{registerRequired}")
	@Size(min = 8, max = 72, message = "{registerPasswordLength}")
	private String password;

	@NotBlank(message = "{registerRequired}")
	private String confirmPassword;

	public String getFullName() {
		return this.fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return this.email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getUsername() {
		return this.username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return this.password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getConfirmPassword() {
		return this.confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}

}
