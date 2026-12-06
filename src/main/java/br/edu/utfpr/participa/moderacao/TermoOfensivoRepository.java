package br.edu.utfpr.participa.moderacao;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TermoOfensivoRepository extends JpaRepository<TermoOfensivo, Long> {
    List<TermoOfensivo> findAllByOrderByTermoAsc();
    boolean existsByTermoIgnoreCase(String termo);
}
