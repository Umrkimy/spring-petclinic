package org.springframework.samples.petclinic.admin;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.samples.petclinic.admin.AdminDashboardService.PetTypeCount;
import org.springframework.samples.petclinic.admin.AdminDashboardService.RecentVisit;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AdminDashboardServiceTests {

	@Autowired
	private AdminDashboardService dashboard;

	@Autowired
	private JdbcClient jdbc;

	@Test
	void showsTenNewestVisitsWithPetAndOwner() {
		LocalDate start = LocalDate.of(2030, 1, 1);
		for (int i = 0; i < 11; i++) {
			this.jdbc.sql("insert into visits (pet_id, visit_date, description) values (?, ?, ?)")
				.params(1, start.plusDays(i / 2), "visit " + i)
				.update();
		}

		var visits = this.dashboard.recentVisits();
		assertThat(visits).hasSize(10);
		for (int i = 0; i < 10; i++) {
			int number = 10 - i;
			assertThat(visits.get(i))
				.isEqualTo(new RecentVisit(start.plusDays(number / 2), "Leo", "George Franklin", "visit " + number));
		}
	}

	@Test
	void countsPetsIncludingTypesWithNoPets() {
		this.jdbc.sql("insert into types (name) values ('turtle')").update();
		assertThat(this.dashboard.petsByType()).contains(new PetTypeCount("cat", 4), new PetTypeCount("turtle", 0));
	}

}
