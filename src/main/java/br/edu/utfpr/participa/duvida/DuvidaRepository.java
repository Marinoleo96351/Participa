package br.edu.utfpr.participa.duvida;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DuvidaRepository extends JpaRepository<Duvida, Long> {

    List<Duvida> findByAulaId(Long aulaId);

    // Participação da aula: só totais, nunca por estudante.
    long countByAulaId(Long aulaId);

    // Histórico do próprio estudante numa turma (mais recentes primeiro).
    List<Duvida> findByAutorIdAndAula_Turma_IdOrderByCriadaEmDesc(Long autorId, Long turmaId);
}