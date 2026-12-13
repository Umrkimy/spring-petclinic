package org.springframework.samples.petclinic.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import(ClinicUserDetailsService.class)
class ClinicUserDetailsServiceTests {

	@Autowired
	private ClinicUserDetailsService service;

	@Autowired
	private UserRepository users;

	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

	@Test
	void loadsSeededAdmin() {
		UserDetails admin = this.service.loadUserByUsername("admin");
		assertThat(admin.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
		assertThat(this.encoder.matches("admin", admin.getPassword())).isTrue();
		assertThat(admin.isEnabled()).isTrue();
	}

	@Test
	void loadsSeededStaff() {
		UserDetails staff = this.service.loadUserByUsername("staff");
		assertThat(staff.getAuthorities()).extracting("authority").containsExactly("ROLE_STAFF");
		assertThat(this.encoder.matches("staff", staff.getPassword())).isTrue();
	}

	@Test
	void unknownUserThrows() {
		assertThrows(UsernameNotFoundException.class, () -> this.service.loadUserByUsername("nobody"));
	}

	@Test
	void disabledUserIsNotEnabled() {
		User user = this.users.findByUsername("staff").orElseThrow();
		user.setEnabled(false);
		this.users.saveAndFlush(user);
		assertThat(this.service.loadUserByUsername("staff").isEnabled()).isFalse();
	}

}
