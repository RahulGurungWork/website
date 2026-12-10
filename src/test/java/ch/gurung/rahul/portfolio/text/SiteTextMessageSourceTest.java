package ch.gurung.rahul.portfolio.text;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * A text changed in the admin panel wins over the default, per language, with placeholders still filled in.
 */
class SiteTextMessageSourceTest {

	private final SiteTextRepository repository = mock(SiteTextRepository.class);

	private final Map<String, String> saved = new HashMap<>();

	private SiteTextMessageSource messages;

	@BeforeEach
	void setUp() {
		StaticMessageSource defaults = new StaticMessageSource();
		defaults.addMessage("home.headline", Locale.ENGLISH, "Curious about the why");
		defaults.addMessage("home.headline", Locale.GERMAN, "Neugierig auf das Warum");
		defaults.addMessage("projects.moreAbout", Locale.ENGLISH, "about {0}");
		given(this.repository.findAll()).willAnswer((invocation) -> Map.copyOf(this.saved));
		this.messages = new SiteTextMessageSource(defaults, provider(this.repository));
	}

	@Test
	void defaultsAreShownWithoutChanges() {
		assertThat(this.messages.getMessage("home.headline", null, Locale.GERMAN)).isEqualTo("Neugierig auf das Warum");
	}

	@Test
	void changedTextWinsInItsLanguageOnly() {
		this.saved.put("en:home.headline", "Building backends");

		assertThat(this.messages.getMessage("home.headline", null, Locale.ENGLISH)).isEqualTo("Building backends");
		assertThat(this.messages.getMessage("home.headline", null, Locale.GERMAN)).isEqualTo("Neugierig auf das Warum");
		assertThat(this.messages.defaultText("home.headline", Locale.ENGLISH)).isEqualTo("Curious about the why");
	}

	@Test
	void placeholdersAreFilledInChangedTexts() {
		this.saved.put("en:projects.moreAbout", "more on {0}");

		assertThat(this.messages.getMessage("projects.moreAbout", new Object[] { "n8n" }, Locale.ENGLISH))
			.isEqualTo("more on n8n");
	}

	@Test
	void changesAreCachedUntilReload() {
		this.messages.getMessage("home.headline", null, Locale.ENGLISH);
		this.saved.put("en:home.headline", "Building backends");
		assertThat(this.messages.getMessage("home.headline", null, Locale.ENGLISH)).isEqualTo("Curious about the why");

		this.messages.reload();

		assertThat(this.messages.getMessage("home.headline", null, Locale.ENGLISH)).isEqualTo("Building backends");
		verify(this.repository, times(2)).findAll();
	}

	@Test
	void databaseProblemsShowTheDefaultsAndAreRetried() {
		given(this.repository.findAll()).willThrow(new DataAccessResourceFailureException("down"))
			.willReturn(Map.of("en:home.headline", "Building backends"));

		assertThat(this.messages.getMessage("home.headline", null, Locale.ENGLISH)).isEqualTo("Curious about the why");
		assertThat(this.messages.getMessage("home.headline", null, Locale.ENGLISH)).isEqualTo("Building backends");
	}

	@Test
	void withoutRepositoryOnlyDefaultsAreShown() {
		StaticMessageSource defaults = new StaticMessageSource();
		defaults.addMessage("home.headline", Locale.ENGLISH, "Curious about the why");
		SiteTextMessageSource withoutDatabase = new SiteTextMessageSource(defaults, provider(null));

		assertThat(withoutDatabase.getMessage("home.headline", null, Locale.ENGLISH)).isEqualTo("Curious about the why");
	}

	@SuppressWarnings("unchecked")
	private static ObjectProvider<SiteTextRepository> provider(SiteTextRepository repository) {
		ObjectProvider<SiteTextRepository> provider = mock(ObjectProvider.class);
		given(provider.getIfAvailable()).willReturn(repository);
		return provider;
	}

}
