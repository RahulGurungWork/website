package ch.gurung.rahul.portfolio.text;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Site texts in the admin panel. Every text of the public site in {@code messages.properties} can be changed in
 * English and German; the texts of the admin panel itself are left out, so a bad edit cannot lock the admin out.
 * Texts are grouped by the first part of their key ({@code home}, {@code about}, ...), in the order of the file.
 */
@Service
public class SiteTextAdminService {

	/**
	 * Longest accepted text, as in the {@code site_text} table.
	 */
	static final int MAX_LENGTH = 4000;

	static final List<String> LANGUAGES = List.of("en", "de");

	private static final List<String> HIDDEN_PREFIXES = List.of("admin.", "typeMismatch");

	private static final Pattern KEY_LINE = Pattern.compile("^([A-Za-z0-9_.\\-]+)\\s*[=:]");

	private static final Pattern ARGUMENT = Pattern.compile("\\{\\d");

	private final SiteTextMessageSource messages;

	private final SiteTextRepository repository;

	/**
	 * Group name to its keys, in file order.
	 */
	private final Map<String, List<String>> groups;

	public SiteTextAdminService(SiteTextMessageSource messages, SiteTextRepository repository,
			@Value("${spring.messages.basename}") String basename) {
		this.messages = messages;
		this.repository = repository;
		this.groups = readGroups(basename + ".properties");
	}

	/**
	 * One group in the list.
	 *
	 * @param name first part of the keys, also the URL segment
	 * @param texts number of texts in the group
	 * @param changed number of those changed in at least one language
	 */
	public record Group(String name, int texts, int changed) {
	}

	/**
	 * One text in the form, in both languages.
	 *
	 * @param key message key
	 * @param en English text as shown in the form
	 * @param de German text as shown in the form
	 * @param defaultEn English default from the file
	 * @param defaultDe German default from the file
	 * @param changedEn the English text differs from the default
	 * @param changedDe the German text differs from the default
	 * @param arguments the text has placeholders such as {@code {0}}
	 * @param rows height of the text areas
	 */
	public record Entry(String key, String en, String de, String defaultEn, String defaultDe, boolean changedEn,
			boolean changedDe, boolean arguments, int rows) {

		public String text(String language) {
			return "de".equals(language) ? this.de : this.en;
		}

		public String defaultText(String language) {
			return "de".equals(language) ? this.defaultDe : this.defaultEn;
		}

		public boolean changed(String language) {
			return "de".equals(language) ? this.changedDe : this.changedEn;
		}

	}

	/**
	 * Why a text was refused; each value has a message {@code admin.texts.error.<name>}.
	 */
	public enum Problem {

		TOO_LONG, PATTERN

	}

	/**
	 * A refused text.
	 *
	 * @param field form field name, {@code <language>:<key>}
	 * @param key message key
	 * @param language {@code en} or {@code de}
	 * @param problem what is wrong
	 */
	public record FieldError(String field, String key, String language, Problem problem) {
	}

	public List<Group> groups() {
		Map<String, String> changed = this.repository.findAll();
		List<Group> result = new ArrayList<>();
		this.groups.forEach((name, keys) -> {
			int count = 0;
			for (String key : keys) {
				if (LANGUAGES.stream().anyMatch((language) -> changed.containsKey(SiteTextRepository.id(language, key)))) {
					count++;
				}
			}
			result.add(new Group(name, keys.size(), count));
		});
		return result;
	}

	public boolean exists(String group) {
		return this.groups.containsKey(group);
	}

	/**
	 * The group's texts as they are now, or empty for an unknown group.
	 */
	public Optional<List<Entry>> entries(String group) {
		return entries(group, null);
	}

	/**
	 * The group's texts, with the values from a refused form in place of the saved ones.
	 */
	public Optional<List<Entry>> entries(String group, Map<String, String> submitted) {
		List<String> keys = this.groups.get(group);
		if (keys == null) {
			return Optional.empty();
		}
		Map<String, String> changed = (submitted == null) ? this.repository.findAll() : Map.of();
		List<Entry> entries = new ArrayList<>(keys.size());
		for (String key : keys) {
			String defaultEn = defaultText(key, "en");
			String defaultDe = defaultText(key, "de");
			String en = current(key, "en", defaultEn, changed, submitted);
			String de = current(key, "de", defaultDe, changed, submitted);
			int longest = Math.max(Math.max(en.length(), de.length()), Math.max(defaultEn.length(), defaultDe.length()));
			entries.add(new Entry(key, en, de, defaultEn, defaultDe, !en.equals(defaultEn), !de.equals(defaultDe),
					ARGUMENT.matcher(defaultEn).find() || ARGUMENT.matcher(defaultDe).find(),
					Math.min(8, longest / 70 + 1)));
		}
		return Optional.of(entries);
	}

	/**
	 * Saves the group's texts: a text equal to the default, or empty, goes back to the default. Fields that are not
	 * submitted stay as they are. Nothing is saved if a text is refused.
	 *
	 * @param submitted form fields {@code <language>:<key>} to text
	 * @return the refused texts, empty if everything was saved
	 * @throws IllegalArgumentException for an unknown group
	 */
	public List<FieldError> save(String group, Map<String, String> submitted) {
		List<String> keys = this.groups.get(group);
		if (keys == null) {
			throw new IllegalArgumentException(group);
		}
		List<FieldError> errors = new ArrayList<>();
		Map<String, String> toSave = new LinkedHashMap<>();
		for (String key : keys) {
			for (String language : LANGUAGES) {
				String field = SiteTextRepository.id(language, key);
				if (!submitted.containsKey(field)) {
					continue;
				}
				String text = normalize(submitted.get(field));
				String defaultText = defaultText(key, language);
				if (text.isEmpty() || text.equals(defaultText)) {
					toSave.put(field, null);
					continue;
				}
				problem(text, defaultText).ifPresentOrElse(
						(problem) -> errors.add(new FieldError(field, key, language, problem)),
						() -> toSave.put(field, text));
			}
		}
		if (!errors.isEmpty()) {
			return errors;
		}
		toSave.forEach((field, text) -> {
			String language = field.substring(0, 2);
			String key = field.substring(3);
			if (text == null) {
				this.repository.delete(language, key);
			}
			else {
				this.repository.save(language, key, text);
			}
		});
		this.messages.reload();
		return List.of();
	}

	static Optional<Problem> problem(String text, String defaultText) {
		if (text.length() > MAX_LENGTH) {
			return Optional.of(Problem.TOO_LONG);
		}
		if (ARGUMENT.matcher(defaultText).find()) {
			try {
				new MessageFormat(text);
			}
			catch (IllegalArgumentException ex) {
				return Optional.of(Problem.PATTERN);
			}
		}
		return Optional.empty();
	}

	/**
	 * Unix line ends, no space at either end.
	 */
	static String normalize(String text) {
		return (text == null) ? "" : text.replace("\r\n", "\n").replace('\r', '\n').strip();
	}

	private String defaultText(String key, String language) {
		String text = this.messages.defaultText(key, Locale.forLanguageTag(language));
		return (text != null) ? text : "";
	}

	private static String current(String key, String language, String defaultText, Map<String, String> changed,
			Map<String, String> submitted) {
		String field = SiteTextRepository.id(language, key);
		if (submitted != null) {
			String text = submitted.get(field);
			return (text != null) ? normalize(text) : defaultText;
		}
		return changed.getOrDefault(field, defaultText);
	}

	/**
	 * Reads the keys from the English file in their order. Lines continuing a value (after a trailing backslash) and
	 * comments are skipped.
	 */
	static Map<String, List<String>> readGroups(String path) {
		String content;
		try {
			content = new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		Map<String, List<String>> groups = new LinkedHashMap<>();
		boolean continuation = false;
		for (String line : content.split("\\R")) {
			boolean continues = line.endsWith("\\");
			if (!continuation) {
				Matcher matcher = KEY_LINE.matcher(line);
				if (matcher.find()) {
					String key = matcher.group(1);
					if (HIDDEN_PREFIXES.stream().noneMatch(key::startsWith)) {
						String group = key.contains(".") ? key.substring(0, key.indexOf('.')) : key;
						groups.computeIfAbsent(group, (ignored) -> new ArrayList<>()).add(key);
					}
				}
			}
			continuation = continues;
		}
		return groups;
	}

}
