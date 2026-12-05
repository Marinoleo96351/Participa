package br.edu.utfpr.participa.termometro;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RespostaTermometroRepository extends JpaRepository<RespostaTermometro, RespostaTermometroId> {

    boolean existsById_TermometroIdAndId_UsuarioId(Long termometroId, Long usuarioId);

    @Query("select count(r) from RespostaTermometro r where r.termometro.aula.turma.id = :turmaId")
    long contarNaTurma(@Param("turmaId") Long turmaId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RespostaTermometro r where r.usuario.id = :usuarioId and r.termometro.aula.turma.id = :turmaId")
    int excluirDoUsuarioNaTurma(@Param("usuarioId") Long usuarioId, @Param("turmaId") Long turmaId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RespostaTermometro r where r.termometro.aula.turma.id = :turmaId")
    int excluirDaTurma(@Param("turmaId") Long turmaId);

    Optional<RespostaTermometro> findById_TermometroIdAndId_UsuarioId(Long termometroId, Long usuarioId);

    // Só somas por opção: nunca devolve quem respondeu.
    @Query("select r.opcao as opcao, count(r) as total "
            + "from RespostaTermometro r where r.id.termometroId = :termometroId group by r.opcao")
    List<ContagemOpcao> contarPorOpcao(@Param("termometroId") Long termometroId);

    // US02: total de respostas de termômetro numa aula (só número, nunca por pessoa).
    @Query("select count(r) from RespostaTermometro r where r.termometro.aula.id = :aulaId")
    long contarPorAula(@Param("aulaId") Long aulaId);

    // US02: quantos termômetros o estudante respondeu numa turma (só o próprio número).
    @Query("select count(r) from RespostaTermometro r "
            + "where r.usuario.id = :usuarioId and r.termometro.aula.turma.id = :turmaId")
    long contarRespondidosPorUsuarioNaTurma(@Param("usuarioId") Long usuarioId, @Param("turmaId") Long turmaId);

    interface ContagemOpcao {

        OpcaoResposta getOpcao();

        long getTotal();
    }
}
