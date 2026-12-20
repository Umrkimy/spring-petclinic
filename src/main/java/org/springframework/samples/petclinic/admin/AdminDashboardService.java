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

	private long count(String sql) {
		return this.jdbcClient.sql(sql).query(Long.class).single();
	}

}