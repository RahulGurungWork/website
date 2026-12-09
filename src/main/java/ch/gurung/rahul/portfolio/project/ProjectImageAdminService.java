package ch.gurung.rahul.portfolio.project;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Screenshots of a project in the admin panel: upload, reorder, delete. The first image is the cover on the project
 * card and the detail page. Only PNG, JPEG, WebP and GIF are accepted, recognised by their first bytes rather than the
 * file name, so nothing that a browser could run (SVG, HTML) is ever served from the site's own address.
 */
@Service
@Transactional
public class ProjectImageAdminService {

	/**
	 * Largest accepted image. The servlet limit in {@code application.yml} is higher, so a slightly too large file
	 * gets this friendly message instead of a failed request.
	 */
	static final int MAX_BYTES = 5 * 1024 * 1024;

	static final int MAX_ALT = 300;

	private final ProjectRepository projects;

	private final ProjectImageRepository images;

	private final ProjectImageDataRepository data;

	public ProjectImageAdminService(ProjectRepository projects, ProjectImageRepository images,
			ProjectImageDataRepository data) {
		this.projects = projects;
		this.images = images;
		this.data = data;
	}

	/**
	 * One image in the admin list.
	 *
	 * @param id image id
	 * @param path file name under {@code /img/projects/}
	 * @param altEn alt text in English
	 * @param altDe alt text in German
	 * @param first first in the order, so it cannot move up (and is the cover)
	 * @param last last in the order, so it cannot move down
	 */
	public record Row(long id, String path, String altEn, String altDe, boolean first, boolean last) {
	}

	/**
	 * Why an upload was refused; each value has a message {@code admin.image.error.<name>}.
	 */
	public enum Problem {

		MISSING, TOO_LARGE, TYPE, ALT_MISSING, ALT_TOO_LONG

	}

	@Transactional(readOnly = true)
	public List<Row> list(long projectId) {
		List<ProjectImage> all = this.images.findByProjectIdOrderBySortOrderAscIdAsc(projectId);
		List<Row> rows = new ArrayList<>(all.size());
		for (int i = 0; i < all.size(); i++) {
			ProjectImage image = all.get(i);
			rows.add(new Row(image.getId(), image.getPath(), image.getAltEn(), image.getAltDe(), i == 0,
					i == all.size() - 1));
		}
		return rows;
	}

	/**
	 * What is wrong with an upload, or empty if it can be saved.
	 */
	public static Optional<Problem> check(byte[] bytes, String altEn, String altDe) {
		if (bytes == null || bytes.length == 0) {
			return Optional.of(Problem.MISSING);
		}
		if (bytes.length > MAX_BYTES) {
			return Optional.of(Problem.TOO_LARGE);
		}
		if (ImageType.of(bytes).isEmpty()) {
			return Optional.of(Problem.TYPE);
		}
		if (isBlank(altEn) || isBlank(altDe)) {
			return Optional.of(Problem.ALT_MISSING);
		}
		if (altEn.strip().length() > MAX_ALT || altDe.strip().length() > MAX_ALT) {
			return Optional.of(Problem.ALT_TOO_LONG);
		}
		return Optional.empty();
	}

	/**
	 * Saves the image at the end of the project's list. Call {@link #check} first.
	 *
	 * @return false if there is no project with this id
	 * @throws IllegalArgumentException if {@link #check} would report a problem
	 */
	public boolean upload(long projectId, byte[] bytes, String altEn, String altDe) {
		check(bytes, altEn, altDe).ifPresent((problem) -> {
			throw new IllegalArgumentException(problem.name());
		});
		Optional<Project> project = this.projects.findById(projectId);
		if (project.isEmpty()) {
			return false;
		}
		ImageType type = ImageType.of(bytes).orElseThrow();
		String path = "upload-" + UUID.randomUUID() + "." + type.extension;
		ProjectImage image = this.images.save(new ProjectImage(project.get(), path, altEn.strip(), altDe.strip(),
				this.images.maxSortOrder(projectId) + ProjectAdminService.SORT_STEP));
		this.data.save(new ProjectImageData(image.getId(), type.contentType, bytes));
		return true;
	}

	/**
	 * Swaps the image with its neighbour; does nothing at either end of the list or for another project's image.
	 */
	public void move(long projectId, long imageId, boolean up) {
		List<ProjectImage> all = this.images.findByProjectIdOrderBySortOrderAscIdAsc(projectId);
		int index = -1;
		for (int i = 0; i < all.size(); i++) {
			if (all.get(i).getId() == imageId) {
				index = i;
			}
		}
		int other = up ? index - 1 : index + 1;
		if (index < 0 || other < 0 || other >= all.size()) {
			return;
		}
		for (int i = 0; i < all.size(); i++) {
			all.get(i).setSortOrder((i + 1) * ProjectAdminService.SORT_STEP);
		}
		ProjectImage a = all.get(index);
		ProjectImage b = all.get(other);
		int sortOrder = a.getSortOrder();
		a.setSortOrder(b.getSortOrder());
		b.setSortOrder(sortOrder);
	}

	/**
	 * Deletes the image and its bytes (the database cascades); ignores another project's image.
	 */
	public void delete(long projectId, long imageId) {
		this.images.findById(imageId)
			.filter((image) -> image.getProject().getId() == projectId)
			.ifPresent(this.images::delete);
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	/**
	 * The accepted formats and their magic numbers.
	 */
	enum ImageType {

		PNG("png", "image/png"), JPEG("jpg", "image/jpeg"), GIF("gif", "image/gif"), WEBP("webp", "image/webp");

		final String extension;

		final String contentType;

		ImageType(String extension, String contentType) {
			this.extension = extension;
			this.contentType = contentType;
		}

		static Optional<ImageType> of(byte[] bytes) {
			if (startsWith(bytes, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
				return Optional.of(PNG);
			}
			if (startsWith(bytes, 0, 0xFF, 0xD8, 0xFF)) {
				return Optional.of(JPEG);
			}
			if (startsWith(bytes, 0, 'G', 'I', 'F', '8', '7', 'a') || startsWith(bytes, 0, 'G', 'I', 'F', '8', '9', 'a')) {
				return Optional.of(GIF);
			}
			if (startsWith(bytes, 0, 'R', 'I', 'F', 'F') && startsWith(bytes, 8, 'W', 'E', 'B', 'P')) {
				return Optional.of(WEBP);
			}
			return Optional.empty();
		}

		private static boolean startsWith(byte[] bytes, int offset, int... expected) {
			if (bytes.length < offset + expected.length) {
				return false;
			}
			for (int i = 0; i < expected.length; i++) {
				if ((bytes[offset + i] & 0xFF) != expected[i]) {
					return false;
				}
			}
			return true;
		}

	}

}
