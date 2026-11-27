package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import cm.renova.gestion.domain.Article;

public interface ArticleRepository extends JpaRepository<Article, Long> {
    Optional<Article> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Article> findByActiveTrueOrderByNameAsc();
    List<Article> findAllByOrderByNameAsc();
    List<Article> findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase(String code, String name);
}
