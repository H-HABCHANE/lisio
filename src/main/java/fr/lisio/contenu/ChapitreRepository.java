package fr.lisio.contenu;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChapitreRepository extends JpaRepository<Chapitre, Long> {

    List<Chapitre> findByNiveauCodeOrderByOrdreAsc(String codeNiveau); // jointure avec niveau, triée

    Optional<Chapitre> findByNiveauCodeAndSlug(String codeNiveau, String slug);
}
