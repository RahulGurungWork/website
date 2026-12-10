package ch.gurung.rahul.portfolio.text;

import ch.gurung.rahul.portfolio.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/**
 * The {@code site_text} table against real PostgreSQL: saving twice replaces, deleting brings the default back.
 */
@DataJpaTest
@Import({ SiteTextRepository.class, TestcontainersConfiguration.class })
class SiteTextRepositoryIT {

	@Autowired
	private SiteTextRepository repository;

	@Test
	void saveReplacesAndDeleteRemoves() {
		assertThat(this.repository.findAll()).isEmpty();

		this.repository.save("en", "home.headline", "First");
		this.repository.save("en", "home.headline", "Second");
		this.repository.save("de", "home.headline", "Zweite");

		assertThat(this.repository.findAll()).containsOnly(
				entry("en:home.headline", "Second"),
				entry("de:home.headline", "Zweite"));

		this.repository.delete("en", "home.headline");

		assertThat(this.repository.findAll()).containsOnlyKeys("de:home.headline");
	}

}
