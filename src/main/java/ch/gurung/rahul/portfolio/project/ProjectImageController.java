package ch.gurung.rahul.portfolio.project;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Serves screenshots uploaded in the admin panel from the database, at the same {@code /img/projects/} address as
 * files in {@code static/img/projects/}. Each upload gets a new random name, so browsers may cache it for a year.
 */
@Controller
public class ProjectImageController {

	private final ProjectImageRepository images;

	public ProjectImageController(ProjectImageRepository images) {
		this.images = images;
	}

	@GetMapping("/img/projects/{name:upload-[0-9a-f-]+\\.(?:png|jpg|gif|webp)}")
	public ResponseEntity<byte[]> image(@PathVariable String name) {
		return this.images.findDataByPath(name)
			.map((data) -> ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(data.getContentType()))
				.cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
				.body(data.getData()))
			.orElseGet(() -> ResponseEntity.notFound().build());
	}

}
