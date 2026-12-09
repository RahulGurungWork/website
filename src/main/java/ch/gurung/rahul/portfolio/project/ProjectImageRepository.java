package ch.gurung.rahul.portfolio.project;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProjectImageRepository extends JpaRepository<ProjectImage, Long> {

	List<ProjectImage> findByProjectIdOrderBySortOrderAscIdAsc(Long projectId);

	@Query("select coalesce(max(i.sortOrder), 0) from ProjectImage i where i.project.id = ?1")
	int maxSortOrder(Long projectId);

	/**
	 * The uploaded bytes for a path such as {@code upload-<uuid>.png}.
	 */
	@Query("select d from ProjectImageData d, ProjectImage i where d.imageId = i.id and i.path = ?1")
	Optional<ProjectImageData> findDataByPath(String path);

}
