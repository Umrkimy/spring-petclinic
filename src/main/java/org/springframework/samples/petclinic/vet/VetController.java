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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Mark Fisher
 * @author Ken Krebs
 * @author Arjen Poutsma
 */
@Controller
class VetController {

	private static final int PAGE_SIZE = 5;

	private final VetRepository vetRepository;

	public VetController(VetRepository vetRepository) {
		this.vetRepository = vetRepository;
	}

	@InitBinder("vetForm")
	void bindVetForm(WebDataBinder binder) {
		binder.setAllowedFields("firstName", "lastName", "specialtyIds");
	}

	@GetMapping("/vets/new")
	public String showAddVetForm(Model model) {
		model.addAttribute("vetForm", new VetForm());
		return showVetForm(false, this.vetRepository.findSpecialties(), model);
	}

	@PostMapping("/vets/new")
	public String addVet(@Valid @ModelAttribute("vetForm") VetForm form, BindingResult errors, Model model,
			RedirectAttributes redirect) {
		return saveVet(new Vet(), form, errors, model, redirect);
	}

	@GetMapping("/vets/{vetId}/edit")
	public String showEditVetForm(@PathVariable int vetId, Model model) {
		Vet vet = findVet(vetId);
		VetForm form = new VetForm();
		form.setFirstName(vet.getFirstName());
		form.setLastName(vet.getLastName());
		form.setSpecialtyIds(vet.getSpecialties().stream().map(Specialty::getId).toList());
		model.addAttribute("vetForm", form);
		return showVetForm(true, this.vetRepository.findSpecialties(), model);
	}

	@PostMapping("/vets/{vetId}/edit")
	public String updateVet(@PathVariable int vetId, @Valid @ModelAttribute("vetForm") VetForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return saveVet(findVet(vetId), form, errors, model, redirect);
	}

	@GetMapping("/vets/{vetId}/delete")
	public String showDeleteVetConfirmation(@PathVariable int vetId, Model model) {
		model.addAttribute("vet", findVet(vetId));
		return "vets/deleteVet";
	}

	@PostMapping("/vets/{vetId}/delete")
	public String deleteVet(@PathVariable int vetId, RedirectAttributes redirect) {
		this.vetRepository.delete(findVet(vetId));
		redirect.addFlashAttribute("vetDeleted", true);
		return "redirect:/vets.html";
	}

	private String saveVet(Vet vet, VetForm form, BindingResult errors, Model model, RedirectAttributes redirect) {
		List<Specialty> specialties = this.vetRepository.findSpecialties();
		List<Integer> specialtyIds = form.getSpecialtyIds();
		Set<Integer> selectedIds = specialtyIds == null ? Set.of() : new HashSet<>(specialtyIds);
		List<Specialty> selected = specialties.stream()
			.filter(specialty -> selectedIds.contains(specialty.getId()))
			.toList();
		if (!errors.hasFieldErrors("specialtyIds") && selected.size() != selectedIds.size()) {
			errors.rejectValue("specialtyIds", "vetSpecialtiesInvalid");
		}
		if (errors.hasErrors()) {
			return showVetForm(!vet.isNew(), specialties, model);
		}

		vet.setFirstName(form.getFirstName());
		vet.setLastName(form.getLastName());
		vet.replaceSpecialties(selected);
		Vet saved = this.vetRepository.save(vet);
		redirect.addAttribute("page", this.vetRepository.countByIdLessThan(saved.getId()) / PAGE_SIZE + 1);
		redirect.addFlashAttribute("vetSaved", true);
		return "redirect:/vets.html";
	}

	private String showVetForm(boolean editing, List<Specialty> specialties, Model model) {
		model.addAttribute("editing", editing);
		model.addAttribute("specialties", specialties);
		return "vets/vetForm";
	}

	private Vet findVet(int vetId) {
		return this.vetRepository.findById(vetId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@GetMapping("/vets.html")
	public String showVetList(@RequestParam(defaultValue = "1") int page, Model model,
			RedirectAttributes redirectAttributes) {
		Page<Vet> paginated = findPaginated(page);
		if (page < 1 || page > Math.max(paginated.getTotalPages(), 1)) {
			redirectAttributes.addAttribute("page", 1);
			return "redirect:/vets.html";
		}
		return addPaginationModel(page, paginated, model);
	}

	private String addPaginationModel(int page, Page<Vet> paginated, Model model) {
		List<Vet> listVets = paginated.getContent();
		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", paginated.getTotalPages());
		model.addAttribute("totalItems", paginated.getTotalElements());
		model.addAttribute("listVets", listVets);
		return "vets/vetList";
	}

	private Page<Vet> findPaginated(int page) {
		int safePage = Math.max(page, 1);
		Pageable pageable = PageRequest.of(safePage - 1, PAGE_SIZE, Sort.by("id"));
		return vetRepository.findAll(pageable);
	}

	@GetMapping({ "/vets" })
	public @ResponseBody Vets showResourcesVetList() {
		// Here we are returning an object of type 'Vets' rather than a collection of Vet
		// objects so it is simpler for JSon/Object mapping
		Vets vets = new Vets();
		vets.getVetList().addAll(this.vetRepository.findAll());
		return vets;
	}

}
