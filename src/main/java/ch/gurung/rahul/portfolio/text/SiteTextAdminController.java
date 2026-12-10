package ch.gurung.rahul.portfolio.text;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin pages for the site texts: a list of groups, and one form per group with every text in English and German.
 */
@Controller
public class SiteTextAdminController {

	private static final String NOTICE = "notice";

	private final SiteTextAdminService service;

	public SiteTextAdminController(SiteTextAdminService service) {
		this.service = service;
	}

	@GetMapping("/{lang:en|de}/admin/texts")
	public String list(Model model) {
		model.addAttribute("groups", this.service.groups());
		return "admin/texts/list";
	}

	@GetMapping("/{lang:en|de}/admin/texts/{group}")
	public String form(@PathVariable String group, Model model) {
		model.addAttribute("group", group);
		model.addAttribute("entries", this.service.entries(group).orElseThrow(SiteTextAdminController::notFound));
		model.addAttribute("errors", Map.of());
		model.addAttribute("languages", SiteTextAdminService.LANGUAGES);
		return "admin/texts/form";
	}

	@PostMapping("/{lang:en|de}/admin/texts/{group}")
	public String save(@PathVariable String lang, @PathVariable String group,
			@RequestParam MultiValueMap<String, String> params, Model model, RedirectAttributes redirect) {
		if (!this.service.exists(group)) {
			throw notFound();
		}
		Map<String, String> submitted = new HashMap<>();
		params.forEach((name, values) -> {
			if ((name.startsWith("en:") || name.startsWith("de:")) && !values.isEmpty()) {
				submitted.put(name, values.get(0));
			}
		});
		List<SiteTextAdminService.FieldError> errors = this.service.save(group, submitted);
		if (errors.isEmpty()) {
			redirect.addFlashAttribute(NOTICE, "admin.texts.saved");
			return "redirect:/" + lang + "/admin/texts/" + group;
		}
		model.addAttribute("group", group);
		model.addAttribute("entries", this.service.entries(group, submitted).orElseThrow());
		Map<String, SiteTextAdminService.FieldError> byField = new LinkedHashMap<>();
		errors.forEach((error) -> byField.put(error.field(), error));
		model.addAttribute("errors", byField);
		model.addAttribute("languages", SiteTextAdminService.LANGUAGES);
		return "admin/texts/form";
	}

	private static ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND);
	}

}
