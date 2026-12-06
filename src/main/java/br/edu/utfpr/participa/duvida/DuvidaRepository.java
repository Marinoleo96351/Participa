package br.edu.utfpr.participa.duvida;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DuvidaRepository extends JpaRepository<Duvida, Long> {

    List<Duvida> findByAulaId(Long aulaId);

    long countByAulaIdAndStatus(Long aulaId, StatusDuvida status);

    // Participação da aula: só totais, nunca por estudante.
    long countByAulaId(Long aulaId);

    // Histórico do próprio estudante numa turma (mais recentes primeiro).
    List<Duvida> findByAutorIdAndAula_Turma_IdOrderByCriadaEmDesc(Long autorId, Long turmaId);
    @Query("select d.id from Duvida d where d.aula.turma.id = :turmaId and d.autor.id = :usuarioId")
    List<Long> listarIdsDoUsuarioNaTurma(@Param("turmaId") Long turmaId, @Param("usuarioId") Long usuarioId);

    @Query("select d.id from Duvida d where d.aula.turma.id = :turmaId")
    List<Long> listarIdsDaTurma(@Param("turmaId") Long turmaId);

    @Query("select count(d) from Duvida d where d.aula.turma.id = :turmaId")
    long contarNaTurma(@Param("turmaId") Long turmaId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Duvida d where d.id in :ids")
    int excluirPorIds(@Param("ids") List<Long> ids);
}
