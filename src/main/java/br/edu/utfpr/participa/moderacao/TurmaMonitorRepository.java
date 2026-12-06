package br.edu.utfpr.participa.moderacao;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TurmaMonitorRepository extends JpaRepository<TurmaMonitor, Long> {
    boolean existsByTurma_IdAndMonitor_Id(Long turmaId, Long monitorId);
    List<TurmaMonitor> findByTurma_IdOrderByMonitor_NomeAsc(Long turmaId);
    List<TurmaMonitor> findByMonitor_IdOrderByTurma_NomeAsc(Long monitorId);
    Optional<TurmaMonitor> findByTurma_IdAndMonitor_Id(Long turmaId, Long monitorId);
}
