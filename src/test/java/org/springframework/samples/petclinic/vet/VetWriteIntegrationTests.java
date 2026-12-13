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

package org.springframework.samples.petclinic.vet;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class VetWriteIntegrationTests {

	private static final PageRequest SECOND_PAGE = PageRequest.of(1, 5, Sort.by("id"));

	private final List<Integer> testVetIds = new ArrayList<>();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private VetRepository vets;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void removeTestVets() {
		for (Integer id : this.testVetIds) {
			this.vets.findById(id).ifPresent(this.vets::delete);
		}
	}

	@Test
	void addsVetWithMultipleSpecialtiesAndShowsItInTheList() throws Exception {
		this.vets.findAll();
		this.vets.findAll(SECOND_PAGE);
		var result = this.mvc
			.perform(post("/vets/new").with(csrf())
				.param("firstName", "Mira")
				.param("lastName", "AddVetTest")
				.param("specialtyIds", "1", "3"))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("vetSaved", true))
			.andReturn();

		Integer id = this.jdbc.queryForObject("select id from vets where last_name = ?", Integer.class, "AddVetTest");
		this.testVetIds.add(id);
		assertThat(this.vets.findById(id).orElseThrow().getSpecialties()).extracting(Specialty::getId)
			.containsExactlyInAnyOrder(1, 3);
		assertThat(this.vets.findAll()).extracting(Vet::getId).contains(id);
		assertThat(this.vets.findAll(SECOND_PAGE).getContent()).extracting(Vet::getId).contains(id);
		this.mvc.perform(get(result.getResponse().getRedirectedUrl()).flashAttrs(result.getFlashMap()))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Mira AddVetTest")))
			.andExpect(content().string(containsString("/vets/new")))
			.andExpect(content().string(containsString("/vets/" + id + "/edit")))
			.andExpect(content().string(containsString("/vets/" + id + "/delete")))
			.andExpect(content().string(containsString(">Edit</a>")))
			.andExpect(content().string(containsString(">Delete</a>")))
			.andExpect(content().string(containsString("Veterinarian saved.")));
	}

	@Test
	void showsNameErrorsAndRejectsAnUnavailableSpecialty() throws Exception {
		int before = this.vets.findAll().size();
		this.mvc
			.perform(post("/vets/new").with(csrf())
				.param("firstName", " ")
				.param("lastName", "x".repeat(31))
				.param("specialtyIds", "1", "99999"))
			.andExpect(status().isOk())
			.andExpect(model().attributeHasFieldErrors("vetForm", "firstName", "lastName", "specialtyIds"))
			.andExpect(content().string(containsString("Enter a name.")))
			.andExpect(content().string(containsString("Use 30 characters or fewer.")))
			.andExpect(content().string(containsString("Choose specialties from the list.")))
			.andExpect(content().string(matchesPattern("(?s).*<input(?=[^>]*name=\"specialtyIds\")"
					+ "(?=[^>]*value=\"1\")(?=[^>]*\\bchecked\\b)[^>]*>.*")));
		assertThat(this.vets.findAll()).hasSize(before);
	}

	@Test
	void editsVetAndCanClearSpecialties() throws Exception {
		Integer id = addTestVet();
		this.vets.findAll();
		this.vets.findAll(SECOND_PAGE);

		this.mvc
			.perform(post("/vets/{id}/edit", id).with(csrf())
				.param("firstName", "New")
				.param("lastName", "Name")
				.param("specialtyIds", "2", "3"))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("vetSaved", true));

		Vet saved = this.vets.findById(id).orElseThrow();
		assertThat(saved.getFirstName()).isEqualTo("New");
		assertThat(saved.getLastName()).isEqualTo("Name");
		assertThat(saved.getSpecialties()).extracting(Specialty::getId).containsExactlyInAnyOrder(2, 3);
		this.mvc.perform(post("/vets/{id}/edit", id).with(csrf()).param("firstName", "New").param("lastName", "Name"))
			.andExpect(status().is3xxRedirection());
		assertThat(this.vets.findById(id).orElseThrow().getSpecialties()).isEmpty();
		assertThat(this.vets.findAll(SECOND_PAGE).getContent()).filteredOn(vet -> vet.getId().equals(id))
			.extracting(Vet::getLastName)
			.containsExactly("Name");
	}

	@Test
	void rejectsInvalidEditWithoutChangingTheVet() throws Exception {
		Integer id = addTestVet();
		this.mvc
			.perform(post("/vets/{id}/edit", id).with(csrf())
				.param("firstName", "Changed")
				.param("lastName", "")
				.param("specialtyIds", "not-a-number"))
			.andExpect(status().isOk())
			.andExpect(model().attributeHasFieldErrors("vetForm", "lastName", "specialtyIds"));
		Vet saved = this.vets.findById(id).orElseThrow();
		assertThat(saved.getFirstName()).isEqualTo("Vet");
		assertThat(saved.getSpecialties()).hasSize(1);
	}

	@Test
	void deletesVetAndItsLinksAndRefreshesBothCachedLists() throws Exception {
		Integer id = addTestVet();
		this.vets.findAll();
		this.vets.findAll(SECOND_PAGE);
		var result = this.mvc.perform(post("/vets/{id}/delete", id).with(csrf()))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("vetDeleted", true))
			.andReturn();

		assertThat(this.vets.findById(id)).isEmpty();
		assertThat(this.jdbc.queryForObject("select count(*) from vet_specialties where vet_id = ?", Integer.class, id))
			.isZero();
		assertThat(this.vets.findSpecialties()).extracting(Specialty::getId).contains(1);
		assertThat(this.vets.findAll()).extracting(Vet::getId).doesNotContain(id);
		assertThat(this.vets.findAll(SECOND_PAGE).getContent()).extracting(Vet::getId).doesNotContain(id);
		this.mvc.perform(get("/vets.html").flashAttrs(result.getFlashMap()))
			.andExpect(content().string(containsString("Veterinarian deleted.")));
	}

	@Test
	void returnsNotFoundForUnknownVetOnWrite() throws Exception {
		this.mvc.perform(post("/vets/99999/edit").with(csrf()).param("firstName", "A").param("lastName", "B"))
			.andExpect(status().isNotFound());
		this.mvc.perform(get("/vets/99999/delete")).andExpect(status().isNotFound());
		this.mvc.perform(post("/vets/99999/delete").with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void hidesManagementLinksAndBlocksStaffOnEveryManagementRoute() throws Exception {
		this.mvc.perform(get("/vets.html"))
			.andExpect(status().isOk())
			.andExpect(content().string(not(containsString("/vets/new"))))
			.andExpect(content().string(not(containsString("/vets/1/edit"))))
			.andExpect(content().string(not(containsString("/vets/1/delete"))));

		for (String path : List.of("/vets/new", "/vets/1/edit", "/vets/1/delete")) {
			this.mvc.perform(get(path)).andExpect(status().isForbidden());
			this.mvc.perform(post(path).with(csrf())).andExpect(status().isForbidden());
		}
	}

	private Integer addTestVet() {
		Vet vet = new Vet();
		vet.setFirstName("Vet");
		vet.setLastName("CrudTest");
		vet.addSpecialty(this.vets.findSpecialties()
			.stream()
			.filter(specialty -> specialty.getId() == 1)
			.findFirst()
			.orElseThrow());
		Integer id = this.vets.save(vet).getId();
		this.testVetIds.add(id);
		return id;
	}

}
