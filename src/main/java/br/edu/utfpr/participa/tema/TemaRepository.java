package br.edu.utfpr.participa.tema;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TemaRepository extends JpaRepository<Tema, Long> {

    List<Tema> findByAulaIdOrderByNome(Long aulaId);

    boolean existsByAulaIdAndNomeIgnoreCase(Long aulaId, String nome);

    Optional<Tema> findByIdAndAulaId(Long id, Long aulaId);
}