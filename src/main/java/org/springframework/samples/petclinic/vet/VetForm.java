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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class VetForm {

	@NotBlank(message = "{vetNameRequired}")
	@Size(max = 30, message = "{vetNameTooLong}")
	private String firstName;

	@NotBlank(message = "{vetNameRequired}")
	@Size(max = 30, message = "{vetNameTooLong}")
	private String lastName;

	private List<Integer> specialtyIds = new ArrayList<>();

	public String getFirstName() {
		return this.firstName;
	}

	public void setFirstName(String firstName) {
		this.firstName = firstName;
	}

	public String getLastName() {
		return this.lastName;
	}

	public void setLastName(String lastName) {
		this.lastName = lastName;
	}

	public List<Integer> getSpecialtyIds() {
		return this.specialtyIds;
	}

	public void setSpecialtyIds(List<Integer> specialtyIds) {
		this.specialtyIds = specialtyIds;
	}

}
