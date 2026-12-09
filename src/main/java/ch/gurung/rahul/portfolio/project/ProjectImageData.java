package ch.gurung.rahul.portfolio.project;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;

import org.springframework.data.domain.Persistable;

/**
 * The bytes of an uploaded {@link ProjectImage}, in their own table so that loading projects never loads them. The id
 * is the image's id, assigned rather than generated, so {@link Persistable} tells Spring Data that a new instance is
 * new: otherwise {@code save} would merge, selecting the row first and copying the bytes once more.
 */
@Entity
public class ProjectImageData implements Persistable<Long> {

	@Id
	private Long imageId;

	private String contentType;

	private byte[] data;

	@Transient
	private boolean isNew = true;

	protected ProjectImageData() {
	}

	ProjectImageData(Long imageId, String contentType, byte[] data) {
		this.imageId = imageId;
		this.contentType = contentType;
		this.data = data;
	}

	public Long getImageId() {
		return this.imageId;
	}

	@Override
	public Long getId() {
		return this.imageId;
	}

	@Override
	public boolean isNew() {
		return this.isNew;
	}

	@PostLoad
	@PostPersist
	void markNotNew() {
		this.isNew = false;
	}

	public String getContentType() {
		return this.contentType;
	}

	public byte[] getData() {
		return this.data;
	}

}
