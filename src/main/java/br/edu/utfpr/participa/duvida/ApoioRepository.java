package br.edu.utfpr.participa.duvida;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ApoioRepository extends JpaRepository<Apoio, ApoioId> {

    boolean existsById_DuvidaIdAndId_UsuarioId(Long duvidaId, Long usuarioId);

    Optional<Apoio> findById_DuvidaIdAndId_UsuarioId(Long duvidaId, Long usuarioId);

    long countById_DuvidaId(Long duvidaId);

    long countById_DuvidaIdAndId_UsuarioId(Long duvidaId, Long usuarioId);

    // US02: total de apoios recebidos pelas dúvidas de uma aula (só número, nunca por pessoa).
    @Query("select count(a) from Apoio a where a.duvida.aula.id = :aulaId")
    long contarPorAula(@Param("aulaId") Long aulaId);

    // US02: quantos apoios o estudante deu nas dúvidas de uma turma (só o próprio número).
    @Query("select count(a) from Apoio a where a.usuario.id = :usuarioId and a.duvida.aula.turma.id = :turmaId")
    long contarDadosPorUsuarioNaTurma(@Param("usuarioId") Long usuarioId, @Param("turmaId") Long turmaId);

    @Query("select a.id.duvidaId as duvidaId, count(a) as total "
            + "from Apoio a where a.id.duvidaId in :duvidaIds group by a.id.duvidaId")
    List<ContagemApoio> contarPorDuvida(@Param("duvidaIds") List<Long> duvidaIds);

    @Query("select a.id.duvidaId from Apoio a where a.id.usuarioId = :usuarioId and a.id.duvidaId in :duvidaIds")
    List<Long> buscarApoiadasPorUsuario(@Param("usuarioId") Long usuarioId, @Param("duvidaIds") List<Long> duvidaIds);

    interface ContagemApoio {

        Long getDuvidaId();

        long getTotal();
    }

    @Query("select count(a) from Apoio a where a.duvida.aula.turma.id = :turmaId")
    long contarNaTurma(@Param("turmaId") Long turmaId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Apoio a where a.duvida.id in :duvidaIds")
    int excluirDasDuvidas(@Param("duvidaIds") List<Long> duvidaIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Apoio a where a.usuario.id = :usuarioId and a.duvida.aula.turma.id = :turmaId")
    int excluirFeitosPeloUsuarioNaTurma(@Param("usuarioId") Long usuarioId, @Param("turmaId") Long turmaId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Apoio a where a.duvida.aula.turma.id = :turmaId")
    int excluirDaTurma(@Param("turmaId") Long turmaId);
}
