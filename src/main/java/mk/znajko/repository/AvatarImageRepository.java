package mk.znajko.repository;

import mk.znajko.model.AvatarImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvatarImageRepository extends JpaRepository<AvatarImage, String> {
}
