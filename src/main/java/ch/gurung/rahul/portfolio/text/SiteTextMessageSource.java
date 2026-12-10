package ch.gurung.rahul.portfolio.text;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.MessageSource;
import org.springframework.context.support.AbstractMessageSource;
import org.springframework.dao.DataAccessException;

/**
 * The application's message source: a text changed in the admin panel ({@link SiteTextRepository}) wins over the
 * default from {@code i18n/messages*.properties}, which is the parent. The changed texts are kept in memory and read
 * again after every save ({@link #reload()}); they are loaded on first use, so the database is not needed while the
 * application context starts, and tests without a database simply see the defaults.
 */
public class SiteTextMessageSource extends AbstractMessageSource {

	private static final Logger log = LoggerFactory.getLogger(SiteTextMessageSource.class);

	private final ObjectProvider<SiteTextRepository> repository;

	private volatile Map<String, String> texts;

	private final Map<String, MessageFormat> formats = new ConcurrentHashMap<>();

	public SiteTextMessageSource(MessageSource defaults, ObjectProvider<SiteTextRepository> repository) {
		this.repository = repository;
		setParentMessageSource(defaults);
	}

	/**
	 * The default text from the properties files, ignoring changes: the pattern as written, arguments not filled in.
	 */
	public String defaultText(String key, Locale locale) {
		MessageSource parent = getParentMessageSource();
		return (parent != null) ? parent.getMessage(key, null, null, locale) : null;
	}

	/**
	 * Reads the changed texts again, after the admin saved some.
	 */
	public void reload() {
		this.texts = null;
		this.formats.clear();
	}

	@Override
	protected String resolveCodeWithoutArguments(String code, Locale locale) {
		return texts().get(SiteTextRepository.id(language(locale), code));
	}

	@Override
	protected MessageFormat resolveCode(String code, Locale locale) {
		String id = SiteTextRepository.id(language(locale), code);
		String text = texts().get(id);
		if (text == null) {
			return null;
		}
		return this.formats.computeIfAbsent(id, (ignored) -> createMessageFormat(text, locale));
	}

	private Map<String, String> texts() {
		Map<String, String> current = this.texts;
		if (current != null) {
			return current;
		}
		SiteTextRepository source = this.repository.getIfAvailable();
		if (source == null) {
			return Map.of();
		}
		try {
			current = Map.copyOf(source.findAll());
			this.texts = current;
			return current;
		}
		catch (DataAccessException ex) {
			// Not cached, so the next request tries again; the site shows the defaults meanwhile.
			log.warn("Could not load site texts, showing the defaults: {}", ex.getMessage());
			return Map.of();
		}
	}

	static String language(Locale locale) {
		return "de".equals(locale.getLanguage()) ? "de" : "en";
	}

}
