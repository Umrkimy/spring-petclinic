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

import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;

import org.springframework.samples.petclinic.TestLogin;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "logging.level.sql=DEBUG")
class AddVetFormIntegrationTests {

	@LocalServerPort
	private int port;

	@Autowired
	private RestTemplateBuilder builder;

	@Autowired
	private Validator validator;

	@Test
	void showsLocalizedFormWithSpecialtyOptionsAndCsrfToken() {
		var client = this.builder.baseUri("http://localhost:" + this.port)
			.defaultHeader(HttpHeaders.COOKIE, TestLogin.sessionCookie(this.port, "admin", "admin"))
			.build();
		var request = RequestEntity.get("/vets/new?lang=de").build();

		var response = client.exchange(request, String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).contains("Tierarzt hinzufügen")
			.containsPattern("<input[^>]*name=\"firstName\"[^>]*>")
			.containsPattern("<input[^>]*name=\"lastName\"[^>]*>")
			.containsPattern("<input(?=[^>]*name=\"specialtyIds\")(?=[^>]*type=\"checkbox\")(?=[^>]*value=\"1\")[^>]*>")
			.containsPattern("<input(?=[^>]*name=\"specialtyIds\")(?=[^>]*type=\"checkbox\")(?=[^>]*value=\"3\")[^>]*>")
			.containsSubsequence("dentistry", "radiology", "surgery")
			.containsPattern("<input type=\"hidden\" name=\"_csrf\" value=\"[^\"]+\"");
	}

	@Test
	void requiresBothNames() {
		VetForm form = new VetForm();
		form.setFirstName(" ");

		assertThat(this.validator.validate(form)).extracting(violation -> violation.getPropertyPath().toString())
			.containsExactlyInAnyOrder("firstName", "lastName");
	}

	@Test
	void limitsEachNameToThirtyCharacters() {
		VetForm form = new VetForm();
		form.setFirstName("a".repeat(31));
		form.setLastName("b".repeat(31));

		assertThat(this.validator.validate(form)).extracting(violation -> violation.getPropertyPath().toString())
			.containsExactlyInAnyOrder("firstName", "lastName");

		form.setFirstName("a".repeat(30));
		form.setLastName("b".repeat(30));
		assertThat(this.validator.validate(form)).isEmpty();
	}

}
