package ch.gurung.rahul.portfolio.project;

import java.util.Arrays;
import java.util.Locale;

import ch.gurung.rahul.portfolio.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Image uploads against real PostgreSQL (migration V8): the first image becomes the cover on the public pages, the
 * bytes can be read back by path, and deleting an image or its project removes the bytes too.
 */
@DataJpaTest
@Import({ ProjectImageAdminService.class, ProjectAdminService.class, ProjectService.class,
		TestcontainersConfiguration.class })
class ProjectImageAdminServiceIT {

	static final byte[] PNG = ProjectImageAdminControllerTest.PNG;

	static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3 };

	@Autowired
	private ProjectImageAdminService service;

	@Autowired
	private ProjectAdminService admin;

	@Autowired
	private ProjectService site;

	@Autowired
	private ProjectImageRepository images;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void firstUploadBecomesTheCoverInThePageLanguage() {
		long id = idOf("n8n-workflow");

		assertThat(this.service.upload(id, PNG, " Overview ", "Übersicht")).isTrue();
		assertThat(this.service.upload(id, JPEG, "Detail", "Detailansicht")).isTrue();
		reload();

		ProjectDetail detail = this.site.publishedProject("n8n-workflow", Locale.GERMAN).orElseThrow();
		assertThat(detail.images()).extracting(ProjectDetail.Image::alt).containsExactly("Übersicht", "Detailansicht");
		assertThat(detail.images().get(0).path()).matches("upload-[0-9a-f-]{36}\\.png");
		assertThat(detail.images().get(1).path()).endsWith(".jpg");
		assertThat(this.site.publishedProjects(Locale.ENGLISH))
			.filteredOn((summary) -> summary.slug().equals("n8n-workflow"))
			.singleElement()
			.satisfies((summary) -> assertThat(summary.cover().alt()).isEqualTo("Overview"));

		ProjectImageData data = this.images.findDataByPath(detail.images().get(0).path()).orElseThrow();
		assertThat(data.getContentType()).isEqualTo("image/png");
		assertThat(data.getData()).isEqualTo(PNG);
	}

	@Test
	void movingDownMakesTheNextImageTheCover() {
		long id = idOf("n8n-workflow");
		this.service.upload(id, PNG, "First", "Erstes");
		this.service.upload(id, JPEG, "Second", "Zweites");
		reload();
		long first = this.service.list(id).get(0).id();

		this.service.move(id, first, false);
		reload();

		assertThat(this.service.list(id)).extracting(ProjectImageAdminService.Row::altEn)
			.containsExactly("Second", "First");
		assertThat(this.service.list(id).get(0).first()).isTrue();
	}

	@Test
	void deletingRemovesTheBytesAndIgnoresOtherProjects() {
		long id = idOf("n8n-workflow");
		this.service.upload(id, PNG, "Overview", "Übersicht");
		reload();
		ProjectImageAdminService.Row row = this.service.list(id).get(0);

		this.service.delete(idOf("lerndoku-generator"), row.id());
		reload();
		assertThat(this.service.list(id)).hasSize(1);

		this.service.delete(id, row.id());
		reload();
		assertThat(this.service.list(id)).isEmpty();
		assertThat(this.images.findDataByPath(row.path())).isEmpty();
		assertThat(this.entityManager.find(ProjectImageData.class, row.id())).isNull();
	}

	@Test
	void deletingTheProjectRemovesItsImages() {
		long id = idOf("n8n-workflow");
		this.service.upload(id, PNG, "Overview", "Übersicht");
		reload();
		long imageId = this.service.list(id).get(0).id();

		this.admin.delete(id);
		reload();

		assertThat(this.entityManager.find(ProjectImageData.class, imageId)).isNull();
	}

	@Test
	void refusesWhatIsNotAnAcceptedImage() {
		long id = idOf("n8n-workflow");
		byte[] tooLarge = Arrays.copyOf(PNG, ProjectImageAdminService.MAX_BYTES + 1);

		assertThat(ProjectImageAdminService.check(tooLarge, "a", "b")).contains(ProjectImageAdminService.Problem.TOO_LARGE);
		assertThat(ProjectImageAdminService.check("<svg/>".getBytes(), "a", "b"))
			.contains(ProjectImageAdminService.Problem.TYPE);
		assertThat(ProjectImageAdminService.check(PNG, "a", " ")).contains(ProjectImageAdminService.Problem.ALT_MISSING);
		assertThatIllegalArgumentException().isThrownBy(() -> this.service.upload(id, new byte[0], "a", "b"));
		assertThat(this.service.upload(999_999, PNG, "a", "b")).isFalse();
	}

	private long idOf(String slug) {
		return this.admin.list(Locale.ENGLISH)
			.stream()
			.filter((row) -> row.slug().equals(slug))
			.findFirst()
			.orElseThrow()
			.id();
	}

	private void reload() {
		this.entityManager.flush();
		this.entityManager.clear();
	}

}
