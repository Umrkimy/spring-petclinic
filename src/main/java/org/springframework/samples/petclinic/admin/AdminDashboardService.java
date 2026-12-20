/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
class AdminDashboardService {

	private final JdbcClient jdbcClient;

	AdminDashboardService(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	long countOwners() {
		return count("select count(*) from owners");
	}

	long countPets() {
		return count("select count(*) from pets");
	}

	long countVets() {
		return count("select count(*) from vets");
	}

	long countVisits() {
		return count("select count(*) from visits");
	}

	long countStaff() {
		return count("select count(*) from users");
	}

	List<RecentVisit> recentVisits() {
		return this.jdbcClient.sql("""
				select v.visit_date, p.name as pet, concat_ws(' ', o.first_name, o.last_name) as owner,
				       v.description
				from visits v
				left join pets p on p.id = v.pet_id
				left join owners o on o.id = p.owner_id
				where v.visit_date is not null
				order by v.visit_date desc, v.id desc
				limit 10
				""").query(RecentVisit.class).list();
	}

	List<PetTypeCount> petsByType() {
		return this.jdbcClient.sql("""
				select t.name as pet_type, count(p.id) as pet_count
				from types t
				left join pets p on p.type_id = t.id
				group by t.id, t.name
				order by t.name
				""").query(PetTypeCount.class).list();
	}

	record RecentVisit(LocalDate visitDate, String pet, String owner, String description) {
	}

	record PetTypeCount(String petType, long petCount) {
	}

	private long count(String sql) {
		return this.jdbcClient.sql(sql).query(Long.class).single();
	}

}