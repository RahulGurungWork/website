package ch.gurung.rahul.portfolio.text;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The {@code site_text} table: texts changed in the admin panel, keyed by message key and language.
 */
@Repository
public class SiteTextRepository {

	private final JdbcClient jdbc;

	public SiteTextRepository(DataSource dataSource) {
		this.jdbc = JdbcClient.create(dataSource);
	}

	/**
	 * All changed texts, keyed by {@link #id(String, String)}.
	 */
	public Map<String, String> findAll() {
		Map<String, String> texts = new HashMap<>();
		this.jdbc.sql("select message_key, locale, text from site_text")
			.query((rs) -> {
				texts.put(id(rs.getString("locale"), rs.getString("message_key")), rs.getString("text"));
			});
		return texts;
	}

	public void save(String locale, String key, String text) {
		this.jdbc.sql("""
				insert into site_text (message_key, locale, text, updated_at) values (:key, :locale, :text, now())
				on conflict (message_key, locale) do update set text = excluded.text, updated_at = now()""")
			.param("key", key)
			.param("locale", locale)
			.param("text", text)
			.update();
	}

	public void delete(String locale, String key) {
		this.jdbc.sql("delete from site_text where message_key = :key and locale = :locale")
			.param("key", key)
			.param("locale", locale)
			.update();
	}

	/**
	 * Map key for one text: {@code de:home.headline}.
	 */
	static String id(String locale, String key) {
		return locale + ":" + key;
	}

}
