package ch.gurung.rahul.portfolio.text;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * Replaces Spring Boot's message source (it backs off when a bean named {@code messageSource} exists) with
 * {@link SiteTextMessageSource}. Its defaults are the bundle named by {@code spring.messages.basename}, read the same
 * way as Spring Boot would (UTF-8, no fallback to the server's language); test slices without this configuration
 * still get that bundle from Spring Boot.
 */
@Configuration(proxyBeanMethods = false)
public class SiteTextConfig {

	@Bean
	SiteTextMessageSource messageSource(@Value("${spring.messages.basename}") String basename,
			ObjectProvider<SiteTextRepository> repository) {
		ResourceBundleMessageSource defaults = new ResourceBundleMessageSource();
		defaults.setBasename(basename);
		defaults.setDefaultEncoding(StandardCharsets.UTF_8.name());
		defaults.setFallbackToSystemLocale(false);
		return new SiteTextMessageSource(defaults, repository);
	}

}
