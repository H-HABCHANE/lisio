package fr.lisio.contenu;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès à la table « niveau » : Spring Data écrit le SQL à partir du nom des méthodes. */
public interface NiveauRepository extends JpaRepository<Niveau, Long> {

    List<Niveau> findAllByOrderByOrdreAsc(); // SELECT ... FROM niveau ORDER BY ordre

    Optional<Niveau> findByCode(String code); // SELECT ... FROM niveau WHERE code = ?
}
