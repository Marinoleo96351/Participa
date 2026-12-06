package br.edu.utfpr.participa.duvida;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaService;
import br.edu.utfpr.participa.aula.dto.ParticipacaoDTO;
import br.edu.utfpr.participa.duvida.dto.HistoricoDTO;
import br.edu.utfpr.participa.termometro.RespostaTermometroRepository;
import br.edu.utfpr.participa.turma.TurmaService;
import br.edu.utfpr.participa.usuario.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class ParticipacaoService {

    private final AulaService aulaService;
    private final TurmaService turmaService;
    private final DuvidaRepository duvidaRepository;
    private final ApoioRepository apoioRepository;
    private final ApoioService apoioService;
    private final RespostaTermometroRepository respostaRepository;

    public ParticipacaoService(AulaService aulaService, TurmaService turmaService,
                               DuvidaRepository duvidaRepository, ApoioRepository apoioRepository,
                               ApoioService apoioService, RespostaTermometroRepository respostaRepository) {
        this.aulaService = aulaService;
        this.turmaService = turmaService;
        this.duvidaRepository = duvidaRepository;
        this.apoioRepository = apoioRepository;
        this.apoioService = apoioService;
        this.respostaRepository = respostaRepository;
    }

    // Só três totais da aula. Nenhum dado por estudante.
    public ParticipacaoDTO participacao(Long aulaId, Usuario professor) {
        Aula aula = aulaService.buscarEVerificarAcesso(aulaId, professor);
        return new ParticipacaoDTO(
                duvidaRepository.countByAulaId(aula.getId()),
                apoioRepository.contarPorAula(aula.getId()),
                respostaRepository.contarPorAula(aula.getId()));
    }

    // Histórico só do próprio usuário logado, naquela turma.
    public HistoricoDTO historico(Long turmaId, Usuario usuario) {
        if (!turmaService.estaMatriculado(turmaId, usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem acesso a esta turma.");
        }
        List<Duvida> minhas = duvidaRepository
                .findByAutorIdAndAula_Turma_IdOrderByCriadaEmDesc(usuario.getId(), turmaId);
        List<Long> ids = minhas.stream().map(Duvida::getId).toList();
        Map<Long, Integer> totais = apoioService.contarPorDuvida(ids);

        List<HistoricoDTO.ItemHistoricoDTO> itens = minhas.stream()
                .map(d -> new HistoricoDTO.ItemHistoricoDTO(
                        d.getTexto(), d.isAnonima(), d.getAula().getNumero(),
                        d.getCriadaEm(), totais.getOrDefault(d.getId(), 0)))
                .toList();

        return new HistoricoDTO(
                minhas.size(),
                apoioRepository.contarDadosPorUsuarioNaTurma(usuario.getId(), turmaId),
                respostaRepository.contarRespondidosPorUsuarioNaTurma(usuario.getId(), turmaId),
                itens);
    }
}