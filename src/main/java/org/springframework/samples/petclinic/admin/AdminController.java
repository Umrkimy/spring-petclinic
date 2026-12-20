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

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class AdminController {

	private final AdminDashboardService dashboardService;

	AdminController(AdminDashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@GetMapping("/admin")
	public String showDashboard(Model model) {
		model.addAttribute("ownerCount", this.dashboardService.countOwners());
		model.addAttribute("petCount", this.dashboardService.countPets());
		model.addAttribute("vetCount", this.dashboardService.countVets());
		model.addAttribute("visitCount", this.dashboardService.countVisits());
		model.addAttribute("staffCount", this.dashboardService.countStaff());
		model.addAttribute("recentVisits", this.dashboardService.recentVisits());
		model.addAttribute("petsByType", this.dashboardService.petsByType());
		return "admin/dashboard";
	}

}