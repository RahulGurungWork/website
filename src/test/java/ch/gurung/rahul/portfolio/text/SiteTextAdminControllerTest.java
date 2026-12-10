package ch.gurung.rahul.portfolio.text;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The texts pages need a login, show each text in both languages with its default, and save only through POST with
 * a CSRF token.
 */
@WebMvcTest(SiteTextAdminController.class)
class SiteTextAdminControllerTest {

	private static final SiteTextAdminService.Entry HEADLINE = new SiteTextAdminService.Entry("home.headline",
			"Building <b>backends</b>", "Neugierig auf das Warum", "Curious about the why", "Neugierig auf das Warum",
			true, false, false, 1);

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private SiteTextAdminService service;

	@Test
	void loggedOutVisitorsAreSentToLogin() throws Exception {
		this.mvc.perform(get("/de/admin/texts")).andExpect(redirectedUrl("/de/admin/login"));
		this.mvc.perform(get("/en/admin/texts/home")).andExpect(redirectedUrl("/en/admin/login"));
		then(this.service).should(never()).entries(anyString());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void listShowsGroupsWithNames() throws Exception {
		given(this.service.groups()).willReturn(List.of(new SiteTextAdminService.Group("home", 20, 2)));

		assertThat(html(get("/de/admin/texts"))).contains("<h1>Texte</h1>", "href=\"/de/admin/texts/home\"",
				">Startseite<", "aria-current=\"page\">Texte</a>");
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void formShowsBothLanguagesEscapedWithDefault() throws Exception {
		given(this.service.entries("home")).willReturn(Optional.of(List.of(HEADLINE)));

		String html = html(get("/en/admin/texts/home"));

		assertThat(html).contains("<h1>Home page</h1>", "action=\"/en/admin/texts/home\"", "name=\"en:home.headline\"",
				"name=\"de:home.headline\"", "id=\"en-home.headline\"", "Building &lt;b&gt;backends&lt;/b&gt;",
				"Curious about the why", ">Changed<")
			.doesNotContain("<b>backends</b>");
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void unknownGroupIsNotFound() throws Exception {
		given(this.service.entries("admin")).willReturn(Optional.empty());

		this.mvc.perform(get("/en/admin/texts/admin")).andExpect(status().isNotFound());
		this.mvc.perform(post("/en/admin/texts/admin").with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void saveNeedsCsrfAndRedirectsWithNotice() throws Exception {
		given(this.service.exists("home")).willReturn(true);
		given(this.service.save(eq("home"), anyMap())).willReturn(List.of());

		this.mvc.perform(post("/de/admin/texts/home").param("en:home.headline", "Hi")).andExpect(status().isForbidden());
		then(this.service).should(never()).save(anyString(), anyMap());

		this.mvc.perform(post("/de/admin/texts/home").with(csrf()).param("en:home.headline", "Hi").param("other", "x"))
			.andExpect(redirectedUrl("/de/admin/texts/home"))
			.andExpect(flash().attribute("notice", "admin.texts.saved"));
		then(this.service).should().save("home", Map.of("en:home.headline", "Hi"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void refusedTextIsShownAgainWithError() throws Exception {
		given(this.service.exists("projects")).willReturn(true);
		given(this.service.save(eq("projects"), anyMap())).willReturn(List.of(new SiteTextAdminService.FieldError(
				"en:projects.moreAbout", "projects.moreAbout", "en", SiteTextAdminService.Problem.PATTERN)));
		given(this.service.entries(eq("projects"), any())).willReturn(Optional.of(List.of(
				new SiteTextAdminService.Entry("projects.moreAbout", "about {0", "über {0}", "about {0}", "über {0}",
						true, false, true, 1))));

		String html = html(post("/en/admin/texts/projects").with(csrf()).param("en:projects.moreAbout", "about {0"));

		assertThat(html).contains("href=\"#en-projects.moreAbout\"", "aria-invalid=\"true\"", "about {0<",
				"A placeholder is not closed");
	}

	private String html(MockHttpServletRequestBuilder request) throws Exception {
		return this.mvc.perform(request).andReturn().getResponse().getContentAsString();
	}

}
