package ch.gurung.rahul.portfolio.project;

import java.io.IOException;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Screenshot actions on the project edit page. Every action returns to the images section of that page with a short
 * notice or error (post/redirect/get). Only reachable when logged in ({@code SecurityConfig}).
 */
@Controller
public class ProjectImageAdminController {

	private final ProjectImageAdminService service;

	public ProjectImageAdminController(ProjectImageAdminService service) {
		this.service = service;
	}

	@PostMapping("/{lang:en|de}/admin/projects/{id}/images")
	public String upload(@PathVariable String lang, @PathVariable long id,
			@RequestParam(required = false) MultipartFile file, @RequestParam(defaultValue = "") String altEn,
			@RequestParam(defaultValue = "") String altDe, RedirectAttributes redirect) throws IOException {
		byte[] bytes = (file != null) ? file.getBytes() : new byte[0];
		Optional<ProjectImageAdminService.Problem> problem = ProjectImageAdminService.check(bytes, altEn, altDe);
		if (problem.isPresent()) {
			redirect.addFlashAttribute("imageError", "admin.image.error." + problem.get().name());
			redirect.addFlashAttribute("altEn", altEn);
			redirect.addFlashAttribute("altDe", altDe);
		}
		else if (this.service.upload(id, bytes, altEn, altDe)) {
			redirect.addFlashAttribute("imageNotice", "admin.image.uploaded");
		}
		else {
			// The project was deleted meanwhile (e.g. in another tab): say so instead of redirecting to its edit page
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		return back(lang, id);
	}

	@PostMapping("/{lang:en|de}/admin/projects/{id}/images/{imageId}/move")
	public String move(@PathVariable String lang, @PathVariable long id, @PathVariable long imageId,
			@RequestParam String direction) {
		this.service.move(id, imageId, "up".equals(direction));
		return back(lang, id);
	}

	@PostMapping("/{lang:en|de}/admin/projects/{id}/images/{imageId}/delete")
	public String delete(@PathVariable String lang, @PathVariable long id, @PathVariable long imageId,
			RedirectAttributes redirect) {
		this.service.delete(id, imageId);
		redirect.addFlashAttribute("imageNotice", "admin.image.deleted");
		return back(lang, id);
	}

	private static String back(String lang, long id) {
		return "redirect:/" + lang + "/admin/projects/" + id + "/edit#images";
	}

}
