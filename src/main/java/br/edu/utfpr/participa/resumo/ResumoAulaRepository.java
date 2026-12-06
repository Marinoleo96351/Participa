package br.edu.utfpr.participa.resumo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResumoAulaRepository extends JpaRepository<ResumoAula, Long> {

    Optional<ResumoAula> findByAulaId(Long aulaId);

    boolean existsByAulaId(Long aulaId);
}