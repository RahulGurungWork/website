package ch.gurung.rahul.portfolio.project;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * The bytes of an uploaded {@link ProjectImage}, in their own table so that loading projects never loads them.
 */
@Entity
public class ProjectImageData {

	@Id
	private Long imageId;

	private String contentType;

	private byte[] data;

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

	public String getContentType() {
		return this.contentType;
	}

	public byte[] getData() {
		return this.data;
	}

}
