package ch.gurung.rahul.portfolio.text;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.support.ResourceBundleMessageSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/**
 * The admin sees every public text from the real message files, and a save stores only real changes.
 */
class SiteTextAdminServiceTest {

	private final SiteTextRepository repository = mock(SiteTextRepository.class);

	private SiteTextAdminService service;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		ResourceBundleMessageSource defaults = new ResourceBundleMessageSource();
		defaults.setBasename("i18n/messages");
		defaults.setDefaultEncoding(StandardCharsets.UTF_8.name());
		defaults.setFallbackToSystemLocale(false);
		ObjectProvider<SiteTextRepository> provider = mock(ObjectProvider.class);
		given(provider.getIfAvailable()).willReturn(this.repository);
		given(this.repository.findAll()).willReturn(Map.of("de:home.headline", "Neue Überschrift"));
		this.service = new SiteTextAdminService(new SiteTextMessageSource(defaults, provider), this.repository,
				"i18n/messages");
	}

	@Test
	void groupsFollowTheFileAndLeaveOutTheAdminTexts() {
		List<SiteTextAdminService.Group> groups = this.service.groups();

		assertThat(groups).extracting(SiteTextAdminService.Group::name)
			.startsWith("site", "layout", "nav")
			.contains("home", "about", "contact", "cv")
			.doesNotContain("admin", "typeMismatch");
		assertThat(groups).filteredOn((group) -> group.name().equals("home"))
			.singleElement()
			.extracting(SiteTextAdminService.Group::changed)
			.isEqualTo(1);
	}

	@Test
	void entriesShowChangedTextAndDefault() {
		SiteTextAdminService.Entry headline = this.service.entries("home")
			.orElseThrow()
			.stream()
			.filter((entry) -> entry.key().equals("home.headline"))
			.findFirst()
			.orElseThrow();

		assertThat(headline.de()).isEqualTo("Neue Überschrift");
		assertThat(headline.changedDe()).isTrue();
		assertThat(headline.changedEn()).isFalse();
		assertThat(headline.en()).isEqualTo(headline.defaultEn()).isNotBlank();
		assertThat(this.service.entries("admin")).isEmpty();
	}

	@Test
	void saveStoresChangesAndRemovesDefaultsAndEmptyFields() {
		String defaultEn = this.service.entries("home").orElseThrow().get(0).defaultEn();
		String firstKey = this.service.entries("home").orElseThrow().get(0).key();

		List<SiteTextAdminService.FieldError> errors = this.service.save("home",
				Map.of("en:home.headline", "  Building backends\r\nwith Java  ", "de:home.headline", "",
						"en:" + firstKey, defaultEn));

		assertThat(errors).isEmpty();
		then(this.repository).should().save("en", "home.headline", "Building backends\nwith Java");
		then(this.repository).should().delete("de", "home.headline");
		if (!firstKey.equals("home.headline")) {
			then(this.repository).should().delete("en", firstKey);
		}
	}

	@Test
	void brokenPlaceholderIsRefusedAndNothingIsSaved() {
		List<SiteTextAdminService.FieldError> errors = this.service.save("projects",
				Map.of("en:projects.moreAbout", "about {0", "en:projects.heading", "Work"));

		assertThat(errors).singleElement()
			.extracting(SiteTextAdminService.FieldError::problem)
			.isEqualTo(SiteTextAdminService.Problem.PATTERN);
		then(this.repository).should(never()).save(anyString(), anyString(), anyString());
	}

	@Test
	void tooLongTextIsRefused() {
		assertThat(SiteTextAdminService.problem("x".repeat(4001), "Default")).contains(
				SiteTextAdminService.Problem.TOO_LONG);
		assertThat(SiteTextAdminService.problem("Text with {braces", "Default")).isEmpty();
	}

}
