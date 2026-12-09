package ch.gurung.rahul.portfolio.project;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Image uploads on the project edit page: login and CSRF token required, only real images with alt texts in both
 * languages are stored, and the public address serves them without a session.
 */
@WebMvcTest({ ProjectImageAdminController.class, ProjectImageController.class })
class ProjectImageAdminControllerTest {

	static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0 };

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private ProjectImageAdminService service;

	@MockitoBean
	private ProjectImageRepository images;

	@Test
	void loggedOutVisitorsCannotUpload() throws Exception {
		this.mvc.perform(multipart("/en/admin/projects/1/images").file(file(PNG)).with(csrf()))
			.andExpect(redirectedUrl("/en/admin/login"));
		this.mvc.perform(post("/en/admin/projects/1/images/2/delete").with(csrf()))
			.andExpect(redirectedUrl("/en/admin/login"));
		then(this.service).should(never()).upload(anyLong(), any(), anyString(), anyString());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void uploadWithoutCsrfTokenIsRejected() throws Exception {
		this.mvc.perform(multipart("/en/admin/projects/1/images").file(file(PNG)))
			.andExpect(status().isForbidden());
		then(this.service).should(never()).upload(anyLong(), any(), anyString(), anyString());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void imageIsStoredAndTheEditPageShown() throws Exception {
		given(this.service.upload(eq(4L), any(), eq("Overview"), eq("Übersicht"))).willReturn(true);

		this.mvc
			.perform(multipart("/de/admin/projects/4/images").file(file(PNG))
				.param("altEn", "Overview")
				.param("altDe", "Übersicht")
				.with(csrf()))
			.andExpect(redirectedUrl("/de/admin/projects/4/edit#images"))
			.andExpect(flash().attribute("imageNotice", "admin.image.uploaded"));
		then(this.service).should().upload(eq(4L), eq(PNG), eq("Overview"), eq("Übersicht"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void uploadToADeletedProjectIsNotFound() throws Exception {
		given(this.service.upload(eq(4L), any(), eq("Overview"), eq("Übersicht"))).willReturn(false);

		this.mvc
			.perform(multipart("/en/admin/projects/4/images").file(file(PNG))
				.param("altEn", "Overview")
				.param("altDe", "Übersicht")
				.with(csrf()))
			.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void fileThatIsNoImageIsRefusedAndAltTextsKept() throws Exception {
		byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>".getBytes();

		this.mvc
			.perform(multipart("/en/admin/projects/4/images").file(file(svg))
				.param("altEn", "Overview")
				.param("altDe", "Übersicht")
				.with(csrf()))
			.andExpect(redirectedUrl("/en/admin/projects/4/edit#images"))
			.andExpect(flash().attribute("imageError", "admin.image.error.TYPE"))
			.andExpect(flash().attribute("altEn", "Overview"));
		then(this.service).should(never()).upload(anyLong(), any(), anyString(), anyString());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void missingAltTextIsRefused() throws Exception {
		this.mvc.perform(multipart("/en/admin/projects/4/images").file(file(PNG)).param("altEn", "Overview").with(csrf()))
			.andExpect(flash().attribute("imageError", "admin.image.error.ALT_MISSING"));
		then(this.service).should(never()).upload(anyLong(), any(), anyString(), anyString());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void moveAndDeleteReturnToTheImages() throws Exception {
		this.mvc.perform(post("/en/admin/projects/4/images/9/move").param("direction", "up").with(csrf()))
			.andExpect(redirectedUrl("/en/admin/projects/4/edit#images"));
		this.mvc.perform(post("/en/admin/projects/4/images/9/delete").with(csrf()))
			.andExpect(redirectedUrl("/en/admin/projects/4/edit#images"));

		then(this.service).should().move(4L, 9L, true);
		then(this.service).should().delete(4L, 9L);
	}

	@Test
	void uploadedImageIsServedPubliclyAndCachedWithoutCookie() throws Exception {
		given(this.images.findDataByPath("upload-0a1b.png"))
			.willReturn(Optional.of(new ProjectImageData(1L, "image/png", PNG)));

		this.mvc.perform(get("/img/projects/upload-0a1b.png"))
			.andExpect(status().isOk())
			.andExpect(content().contentType("image/png"))
			.andExpect(content().bytes(PNG))
			.andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"))
			.andExpect(header().doesNotExist("Set-Cookie"));
		this.mvc.perform(get("/img/projects/upload-ffff.png")).andExpect(status().isNotFound());
	}

	private static MockMultipartFile file(byte[] bytes) {
		return new MockMultipartFile("file", "screenshot.png", "image/png", bytes);
	}

}
