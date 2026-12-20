package org.springframework.samples.petclinic.system;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.samples.petclinic.PetClinicApplication;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = PetClinicApplication.class)
@AutoConfigureMockMvc
class SecurityConfigTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void homeIsPublic() throws Exception {
		this.mockMvc.perform(get("/")).andExpect(status().isOk());
	}

	@Test
	void loggedOutUserIsSentToLogin() throws Exception {
		this.mockMvc.perform(get("/owners/find")).andExpect(redirectedUrl("/login"));
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void staffCanOpenOwners() throws Exception {
		this.mockMvc.perform(get("/owners/find")).andExpect(status().isOk());
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void staffCannotOpenAdminPages() throws Exception {
		this.mockMvc.perform(get("/admin")).andExpect(status().isForbidden());
		this.mockMvc.perform(get("/vets/new")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void adminCanOpenAdminPages() throws Exception {
		this.mockMvc.perform(get("/admin"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("class=\"nav-link active\" href=\"/admin\"")));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void navbarShowsDashboardForAdmin() throws Exception {
		this.mockMvc.perform(get("/")).andExpect(content().string(containsString("href=\"/admin\"")));
	}

	@Test
	void seededAdminCanLogIn() throws Exception {
		this.mockMvc.perform(formLogin().user("admin").password("admin"))
			.andExpect(redirectedUrl("/"))
			.andExpect(authenticated().withRoles("ADMIN"));
	}

	@Test
	void loginPageShowsForm() throws Exception {
		this.mockMvc.perform(get("/login"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("id=\"login-form\"")))
			.andExpect(content().string(containsString("name=\"_csrf\"")));
	}

	@Test
	void loginPageShowsErrorAndLogoutMessages() throws Exception {
		this.mockMvc.perform(get("/login").param("error", ""))
			.andExpect(content().string(containsString("Wrong username or password")));
		this.mockMvc.perform(get("/login").param("logout", ""))
			.andExpect(content().string(containsString("You have been logged out")));
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void logoutGoesBackToLogin() throws Exception {
		this.mockMvc.perform(logout()).andExpect(redirectedUrl("/login?logout")).andExpect(unauthenticated());
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void navbarShowsLogoutWhenLoggedIn() throws Exception {
		this.mockMvc.perform(get("/"))
			.andExpect(content().string(containsString("action=\"/logout\"")))
			.andExpect(content().string(not(containsString("href=\"/admin\""))));
	}

	@Test
	void navbarShowsLoginWhenLoggedOut() throws Exception {
		this.mockMvc.perform(get("/"))
			.andExpect(content().string(containsString("href=\"/login\"")))
			.andExpect(content().string(not(containsString("href=\"/admin\""))))
			.andExpect(content().string(not(containsString("action=\"/logout\""))));
	}

	@Test
	void wrongPasswordFails() throws Exception {
		this.mockMvc.perform(formLogin().user("staff").password("wrong"))
			.andExpect(redirectedUrl("/login?error"))
			.andExpect(unauthenticated());
	}

}
