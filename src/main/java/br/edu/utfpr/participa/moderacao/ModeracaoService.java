package br.edu.utfpr.participa.moderacao;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaRepository;
import br.edu.utfpr.participa.duvida.ApoioService;
import br.edu.utfpr.participa.duvida.Duvida;
import br.edu.utfpr.participa.duvida.DuvidaMapper;
import br.edu.utfpr.participa.duvida.DuvidaRepository;
import br.edu.utfpr.participa.duvida.StatusDuvida;
import br.edu.utfpr.participa.duvida.dto.DuvidaDTO;
import br.edu.utfpr.participa.moderacao.dto.*;
import br.edu.utfpr.participa.turma.Turma;
import br.edu.utfpr.participa.turma.TurmaRepository;
import br.edu.utfpr.participa.usuario.Perfil;
import br.edu.utfpr.participa.usuario.Usuario;
import br.edu.utfpr.participa.usuario.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class ModeracaoService {

    private final AulaRepository aulaRepository;
    private final TurmaRepository turmaRepository;
    private final DuvidaRepository duvidaRepository;
    private final TermoOfensivoRepository termoRepository;
    private final TurmaMonitorRepository monitorRepository;
    private final UsuarioRepository usuarioRepository;
    private final DuvidaMapper duvidaMapper;
    private final ApoioService apoioService;

    public ModeracaoService(AulaRepository aulaRepository, TurmaRepository turmaRepository,
                            DuvidaRepository duvidaRepository, TermoOfensivoRepository termoRepository,
                            TurmaMonitorRepository monitorRepository, UsuarioRepository usuarioRepository,
                            DuvidaMapper duvidaMapper, ApoioService apoioService) {
        this.aulaRepository = aulaRepository;
        this.turmaRepository = turmaRepository;
        this.duvidaRepository = duvidaRepository;
        this.termoRepository = termoRepository;
        this.monitorRepository = monitorRepository;
        this.usuarioRepository = usuarioRepository;
        this.duvidaMapper = duvidaMapper;
        this.apoioService = apoioService;
    }

    @Transactional(readOnly = true)
    public List<TurmaModeracaoDTO> listarTurmas(Usuario usuario) {
        List<Turma> turmas = usuario.getPerfil() == Perfil.PROFESSOR
                ? turmaRepository.findByProfessorIdOrderByNomeAsc(usuario.getId())
                : monitorRepository.findByMonitor_IdOrderByTurma_NomeAsc(usuario.getId()).stream()
                    .map(TurmaMonitor::getTurma).toList();
        return turmas.stream().map(turma -> new TurmaModeracaoDTO(turma.getId(), turma.getNome(),
                aulaRepository.findByTurmaIdOrderByNumeroDesc(turma.getId()).stream()
                        .map(aula -> new AulaModeracaoDTO(aula.getId(), aula.getNumero(), aula.getTitulo(),
                                aula.getSituacao().name())).toList())).toList();
    }

    @Transactional(readOnly = true)
    public long contarPendentes(Usuario usuario) {
        return listarTurmas(usuario).stream().flatMap(turma -> turma.aulas().stream())
                .mapToLong(aula -> duvidaRepository.countByAulaIdAndStatus(aula.id(), StatusDuvida.PENDENTE))
                .sum();
    }

    @Transactional(readOnly = true)
    public List<DuvidaDTO> listarPendentes(Long aulaId, Usuario usuario) {
        Aula aula = buscarAulaPermitida(aulaId, usuario);
        return duvidaRepository.findByAulaId(aula.getId()).stream()
                .filter(duvida -> duvida.getStatus() == StatusDuvida.PENDENTE)
                .map(duvida -> mapear(duvida, usuario, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicadasDTO listarPublicadas(Long aulaId, Usuario usuario) {
        Aula aula = buscarAulaPermitida(aulaId, usuario);
        List<Duvida> todas = duvidaRepository.findByAulaId(aula.getId());
        List<DuvidaDTO> publicadas = todas.stream()
                .filter(duvida -> duvida.getStatus() == StatusDuvida.PUBLICADA)
                .map(duvida -> mapear(duvida, usuario, false)).toList();
        long ocultadas = todas.stream().filter(duvida -> duvida.getStatus() == StatusDuvida.OCULTA).count();
        return new PublicadasDTO(publicadas, ocultadas);
    }

    @Transactional
    public DuvidaDTO publicar(Long duvidaId, Usuario usuario) {
        Duvida duvida = buscarDuvidaPermitida(duvidaId, usuario);
        if (duvida.getStatus() != StatusDuvida.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A dúvida não está aguardando moderação.");
        }
        duvida.moderar(StatusDuvida.PUBLICADA);
        return mapear(duvidaRepository.save(duvida), usuario, false);
    }

    @Transactional
    public DuvidaDTO ocultar(Long duvidaId, Usuario usuario) {
        Duvida duvida = buscarDuvidaPermitida(duvidaId, usuario);
        if (duvida.getStatus() != StatusDuvida.PUBLICADA && duvida.getStatus() != StatusDuvida.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A dúvida já está oculta.");
        }
        duvida.moderar(StatusDuvida.OCULTA);
        return mapear(duvidaRepository.save(duvida), usuario, false);
    }

    @Transactional(readOnly = true)
    public List<TermoDTO> listarTermos() {
        return termoRepository.findAllByOrderByTermoAsc().stream()
                .map(termo -> new TermoDTO(termo.getId(), termo.getTermo())).toList();
    }

    @Transactional
    public TermoDTO adicionarTermo(String termoBruto) {
        String termo = termoBruto == null ? "" : termoBruto.trim().toLowerCase(Locale.ROOT);
        if (termo.isBlank() || termo.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um termo com até 80 caracteres.");
        }
        if (termoRepository.existsByTermoIgnoreCase(termo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esse termo já está na lista.");
        }
        TermoOfensivo salvo = termoRepository.save(new TermoOfensivo(termo));
        return new TermoDTO(salvo.getId(), salvo.getTermo());
    }

    @Transactional
    public void removerTermo(Long termoId) {
        TermoOfensivo termo = termoRepository.findById(termoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Termo não encontrado."));
        termoRepository.delete(termo);
    }

    @Transactional(readOnly = true)
    public List<MonitorDTO> listarMonitores(Long turmaId, Usuario professor) {
        buscarTurmaDoProfessor(turmaId, professor);
        return monitorRepository.findByTurma_IdOrderByMonitor_NomeAsc(turmaId).stream()
                .map(TurmaMonitor::getMonitor).map(this::monitorDTO).toList();
    }

    @Transactional
    public MonitorDTO adicionarMonitor(Long turmaId, String emailBruto, Usuario professor) {
        Turma turma = buscarTurmaDoProfessor(turmaId, professor);
        String email = emailBruto == null ? "" : emailBruto.trim();
        Usuario monitor = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        if (monitor.getPerfil() == Perfil.PROFESSOR) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Um professor não pode ser monitor.");
        }
        if (monitor.getPerfil() == Perfil.ESTUDANTE) {
            monitor.promoverAMonitor();
            usuarioRepository.save(monitor);
        }
        if (!monitorRepository.existsByTurma_IdAndMonitor_Id(turmaId, monitor.getId())) {
            monitorRepository.save(new TurmaMonitor(turma, monitor));
        }
        return monitorDTO(monitor);
    }

    @Transactional
    public void removerMonitor(Long turmaId, Long usuarioId, Usuario professor) {
        buscarTurmaDoProfessor(turmaId, professor);
        TurmaMonitor registro = monitorRepository.findByTurma_IdAndMonitor_Id(turmaId, usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor não encontrado nesta turma."));
        monitorRepository.delete(registro);
    }

    private Aula buscarAulaPermitida(Long aulaId, Usuario usuario) {
        Aula aula = aulaRepository.findById(aulaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aula não encontrada."));
        verificarAcesso(aula.getTurma(), usuario);
        return aula;
    }

    private Duvida buscarDuvidaPermitida(Long duvidaId, Usuario usuario) {
        Duvida duvida = duvidaRepository.findById(duvidaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dúvida não encontrada."));
        verificarAcesso(duvida.getAula().getTurma(), usuario);
        return duvida;
    }

    private void verificarAcesso(Turma turma, Usuario usuario) {
        boolean permitido = usuario.getPerfil() == Perfil.PROFESSOR
                ? turma.getProfessor().getId().equals(usuario.getId())
                : monitorRepository.existsByTurma_IdAndMonitor_Id(turma.getId(), usuario.getId());
        if (!permitido) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não modera esta turma.");
    }

    private Turma buscarTurmaDoProfessor(Long turmaId, Usuario professor) {
        return turmaRepository.findByIdAndProfessorId(turmaId, professor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turma não encontrada."));
    }

    private DuvidaDTO mapear(Duvida duvida, Usuario usuario, boolean incluirTermo) {
        int apoios = apoioService.contarPorDuvida(List.of(duvida.getId())).getOrDefault(duvida.getId(), 0);
        return duvidaMapper.toDTO(duvida, usuario, apoios, false, incluirTermo);
    }

    private MonitorDTO monitorDTO(Usuario usuario) {
        return new MonitorDTO(usuario.getId(), usuario.getNome(), usuario.getEmail());
    }
}
