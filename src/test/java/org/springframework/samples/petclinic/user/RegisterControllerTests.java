package org.springframework.samples.petclinic.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegisterControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository users;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private MockHttpServletRequestBuilder register(String username, String email, String password, String confirm) {
		return post("/register").with(csrf())
			.param("fullName", "Siti Aminah")
			.param("email", email)
			.param("username", username)
			.param("password", password)
			.param("confirmPassword", confirm);
	}

	@Test
	void registerPageIsPublic() throws Exception {
		this.mockMvc.perform(get("/register"))
			.andExpect(status().isOk())
			.andExpect(view().name("register"))
			.andExpect(content().string(containsString("id=\"register-form\"")))
			.andExpect(content().string(containsString("name=\"_csrf\"")));
	}

	@Test
	void loginPageLinksToRegister() throws Exception {
		this.mockMvc.perform(get("/login")).andExpect(content().string(containsString("href=\"/register\"")));
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void loggedInUserIsSentHome() throws Exception {
		this.mockMvc.perform(get("/register")).andExpect(redirectedUrl("/"));
	}

	@Test
	void validFormCreatesStaffAccount() throws Exception {
		this.mockMvc.perform(register("siti", "Siti@Clinic.com", "password123", "password123"))
			.andExpect(redirectedUrl("/login?registered"));

		User user = this.users.findByUsername("siti").orElseThrow();
		assertThat(user.getRole()).isEqualTo(Role.STAFF);
		assertThat(user.getFullName()).isEqualTo("Siti Aminah");
		assertThat(user.getEmail()).isEqualTo("siti@clinic.com");
		assertThat(user.isEnabled()).isTrue();
		assertThat(user.getPassword()).isNotEqualTo("password123");
		assertThat(this.passwordEncoder.matches("password123", user.getPassword())).isTrue();
	}

	@Test
	void newAccountCanLogIn() throws Exception {
		this.mockMvc.perform(register("siti", "siti@clinic.com", "password123", "password123"));
		this.mockMvc.perform(formLogin().user("siti").password("password123"))
			.andExpect(authenticated().withRoles("STAFF"));
	}

	@Test
	void loginPageShowsRegisteredMessage() throws Exception {
		this.mockMvc.perform(get("/login").param("registered", ""))
			.andExpect(content().string(containsString("Account created. You can log in now.")));
	}

	@Test
	void blankFieldsAreRejected() throws Exception {
		this.mockMvc.perform(post("/register").with(csrf()))
			.andExpect(status().isOk())
			.andExpect(view().name("register"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "fullName", "NotBlank"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "email", "NotBlank"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "NotBlank"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "password", "NotBlank"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "confirmPassword", "NotBlank"))
			.andExpect(content().string(containsString("This field is required.")));
	}

	@Test
	void badEmailIsRejected() throws Exception {
		this.mockMvc.perform(register("siti", "not-an-email", "password123", "password123"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "email", "Email"))
			.andExpect(content().string(containsString("Enter a valid email address.")));
	}

	@Test
	void shortPasswordIsRejected() throws Exception {
		this.mockMvc.perform(register("siti", "siti@clinic.com", "short", "short"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "password", "Size"));
	}

	@Test
	void badUsernameIsRejected() throws Exception {
		this.mockMvc.perform(register("si ti", "siti@clinic.com", "password123", "password123"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "Pattern"));
	}

	@Test
	void differentPasswordsAreRejected() throws Exception {
		this.mockMvc.perform(register("siti", "siti@clinic.com", "password123", "password456"))
			.andExpect(
					model().attributeHasFieldErrorCode("registerForm", "confirmPassword", "registerPasswordMismatch"))
			.andExpect(content().string(containsString("Passwords do not match.")));
		assertThat(this.users.findByUsername("siti")).isEmpty();
	}

	@Test
	void takenUsernameIsRejected() throws Exception {
		this.mockMvc.perform(register("Staff", "new@clinic.com", "password123", "password123"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "registerUsernameTaken"))
			.andExpect(content().string(containsString("This username is already taken.")));
	}

	@Test
	void takenEmailIsRejected() throws Exception {
		this.mockMvc.perform(register("newstaff", "STAFF@petclinic.local", "password123", "password123"))
			.andExpect(model().attributeHasFieldErrorCode("registerForm", "email", "registerEmailTaken"))
			.andExpect(content().string(containsString("This email is already registered.")));
	}

	@Test
	void roleCannotBeSentInForm() throws Exception {
		this.mockMvc.perform(register("siti", "siti@clinic.com", "password123", "password123").param("role", "ADMIN"))
			.andExpect(redirectedUrl("/login?registered"));
		assertThat(this.users.findByUsername("siti").orElseThrow().getRole()).isEqualTo(Role.STAFF);
	}

	@Test
	void postWithoutCsrfIsBlocked() throws Exception {
		this.mockMvc.perform(post("/register").param("username", "siti")).andExpect(status().isForbidden());
	}

}
