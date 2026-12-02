package fr.lisio.contenu;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LeconRepository extends JpaRepository<Lecon, Long> {

    List<Lecon> findByChapitreIdOrderByOrdreAsc(Long chapitreId);

    Optional<Lecon> findByChapitreIdAndSlug(Long chapitreId, String slug);
}
