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

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import org.springframework.samples.petclinic.TestLogin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "logging.level.sql=DEBUG")
class VetManagementIntegrationTests {

	@LocalServerPort
	private int port;

	@Autowired
	private RestTemplateBuilder builder;

	@Test
	void showsEditFormWithExistingNamesAndSpecialties() {
		var client = this.builder.baseUri("http://localhost:" + this.port)
			.defaultHeader(HttpHeaders.COOKIE, TestLogin.sessionCookie(this.port, "admin", "admin"))
			.build();

		var response = client.getForEntity("/vets/3/edit", String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).contains("Edit Veterinarian")
			.containsPattern("<input(?=[^>]*name=\"firstName\")(?=[^>]*value=\"Linda\")[^>]*>")
			.containsPattern("<input(?=[^>]*name=\"lastName\")(?=[^>]*value=\"Douglas\")[^>]*>")
			.containsPattern("<input(?=[^>]*name=\"specialtyIds\")(?=[^>]*value=\"3\")(?=[^>]*\\bchecked\\b)[^>]*>")
			.containsPattern("<input(?=[^>]*name=\"specialtyIds\")(?=[^>]*value=\"2\")(?=[^>]*\\bchecked\\b)[^>]*>");
	}

	@Test
	void editForUnknownVetReturnsNotFound() {
		var client = this.builder.baseUri("http://localhost:" + this.port)
			.defaultHeader(HttpHeaders.COOKIE, TestLogin.sessionCookie(this.port, "admin", "admin"))
			.build();

		assertThatThrownBy(() -> client.getForEntity("/vets/99999/edit", String.class))
			.isInstanceOf(HttpClientErrorException.NotFound.class);
	}

	@Test
	void showsConfirmationForSelectedVetWithoutDeleting() {
		var client = this.builder.baseUri("http://localhost:" + this.port)
			.defaultHeader(HttpHeaders.COOKIE, TestLogin.sessionCookie(this.port, "admin", "admin"))
			.build();

		var response = client.getForEntity("/vets/3/delete", String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).contains("Delete this veterinarian?", "Linda Douglas")
			.containsPattern("<input type=\"hidden\" name=\"_csrf\" value=\"[^\"]+\"")
			.containsPattern("<button[^>]*type=\"submit\"[^>]*>Delete</button>");
		assertThat(client.getForEntity("/vets/3/edit", String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
	}

}
