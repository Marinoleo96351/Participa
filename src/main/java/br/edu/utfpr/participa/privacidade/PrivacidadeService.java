package br.edu.utfpr.participa.privacidade;

import br.edu.utfpr.participa.duvida.ApoioRepository;
import br.edu.utfpr.participa.duvida.DuvidaRepository;
import br.edu.utfpr.participa.turma.MatriculaRepository;
import br.edu.utfpr.participa.turma.Turma;
import br.edu.utfpr.participa.turma.TurmaRepository;
import br.edu.utfpr.participa.termometro.RespostaTermometroRepository;
import br.edu.utfpr.participa.usuario.Perfil;
import br.edu.utfpr.participa.usuario.Usuario;
import br.edu.utfpr.participa.usuario.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class PrivacidadeService {

    private static final ZoneId FUSO_PADRAO = ZoneId.of("America/Sao_Paulo");

    private final UsuarioRepository usuarioRepository;
    private final TurmaRepository turmaRepository;
    private final MatriculaRepository matriculaRepository;
    private final DuvidaRepository duvidaRepository;
    private final ApoioRepository apoioRepository;
    private final RespostaTermometroRepository respostaTermometroRepository;
    private final ParticipacaoAgregadaRepository participacaoAgregadaRepository;

    public PrivacidadeService(UsuarioRepository usuarioRepository,
                              TurmaRepository turmaRepository,
                              MatriculaRepository matriculaRepository,
                              DuvidaRepository duvidaRepository,
                              ApoioRepository apoioRepository,
                              RespostaTermometroRepository respostaTermometroRepository,
                              ParticipacaoAgregadaRepository participacaoAgregadaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.turmaRepository = turmaRepository;
        this.matriculaRepository = matriculaRepository;
        this.duvidaRepository = duvidaRepository;
        this.apoioRepository = apoioRepository;
        this.respostaTermometroRepository = respostaTermometroRepository;
        this.participacaoAgregadaRepository = participacaoAgregadaRepository;
    }

    @Transactional
    public void aceitarTermo(Usuario usuarioDaSessao) {
        Usuario usuario = usuarioRepository.findById(usuarioDaSessao.getId())
                .orElseThrow(() -> new IllegalStateException("Usuário da sessão não encontrado."));
        Instant instante = usuario.getAceiteTermoEm() == null ? Instant.now() : usuario.getAceiteTermoEm();
        usuario.registrarAceiteTermo(instante);
        usuarioDaSessao.registrarAceiteTermo(instante);
    }

    @Transactional
    public void registrarOrientacaoVista(Usuario usuarioDaSessao) {
        Usuario usuario = usuarioRepository.findById(usuarioDaSessao.getId())
                .orElseThrow(() -> new IllegalStateException("Usuário da sessão não encontrado."));
        Instant instante = usuario.getOrientacaoVistaEm() == null ? Instant.now() : usuario.getOrientacaoVistaEm();
        usuario.registrarOrientacaoVista(instante);
        usuarioDaSessao.registrarOrientacaoVista(instante);
    }

    @Transactional
    public int excluirContribuicoes(Long turmaId, Usuario usuario) {
        if (usuario.getPerfil() != Perfil.ESTUDANTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente estudantes podem excluir contribuições.");
        }
        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turma não encontrada."));
        if (!matriculaRepository.existsById_TurmaIdAndId_UsuarioId(turma.getId(), usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não está matriculado nesta turma.");
        }

        List<Long> idsDasDuvidas = duvidaRepository.listarIdsDoUsuarioNaTurma(turmaId, usuario.getId());
        if (!idsDasDuvidas.isEmpty()) {
            // Remove também apoios de outras pessoas que dependem dessas dúvidas.
            apoioRepository.excluirDasDuvidas(idsDasDuvidas);
        }
        apoioRepository.excluirFeitosPeloUsuarioNaTurma(usuario.getId(), turmaId);
        int duvidasApagadas = idsDasDuvidas.isEmpty() ? 0 : duvidaRepository.excluirPorIds(idsDasDuvidas);
        respostaTermometroRepository.excluirDoUsuarioNaTurma(usuario.getId(), turmaId);
        return duvidasApagadas;
    }

    @Transactional
    public int apagarDadosDeTurmasVencidas() {
        LocalDate hoje = LocalDate.now(FUSO_PADRAO);
        List<Turma> vencidas = turmaRepository.findByFimSemestreBeforeAndDadosApagadosEmIsNullOrderByIdAsc(hoje);
        int processadas = 0;
        for (Turma turma : vencidas) {
            long totalDuvidas = duvidaRepository.contarNaTurma(turma.getId());
            long totalApoios = apoioRepository.contarNaTurma(turma.getId());
            long totalRespostas = respostaTermometroRepository.contarNaTurma(turma.getId());
            Instant gravadaEm = Instant.now();

            ParticipacaoAgregada agregado = participacaoAgregadaRepository.findById(turma.getId())
                    .orElseGet(() -> new ParticipacaoAgregada(turma.getId(), 0, 0, 0, gravadaEm));
            agregado.atualizar(totalDuvidas, totalApoios, totalRespostas, gravadaEm);
            participacaoAgregadaRepository.save(agregado);

            List<Long> idsDasDuvidas = duvidaRepository.listarIdsDaTurma(turma.getId());
            respostaTermometroRepository.excluirDaTurma(turma.getId());
            apoioRepository.excluirDaTurma(turma.getId());
            if (!idsDasDuvidas.isEmpty()) duvidaRepository.excluirPorIds(idsDasDuvidas);
            turma.marcarDadosApagadosEm(Instant.now());
            turmaRepository.save(turma);
            processadas++;
        }
        return processadas;
    }
}
