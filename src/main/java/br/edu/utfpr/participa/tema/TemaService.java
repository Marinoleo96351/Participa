package br.edu.utfpr.participa.tema;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaService;
import br.edu.utfpr.participa.duvida.Duvida;
import br.edu.utfpr.participa.duvida.DuvidaMapper;
import br.edu.utfpr.participa.duvida.DuvidaRepository;
import br.edu.utfpr.participa.duvida.StatusDuvida;
import br.edu.utfpr.participa.duvida.ApoioService;
import br.edu.utfpr.participa.duvida.dto.DuvidaDTO;
import br.edu.utfpr.participa.tema.dto.GrupoTemaDTO;
import br.edu.utfpr.participa.usuario.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class TemaService {

    private final TemaRepository temaRepository;
    private final DuvidaRepository duvidaRepository;
    private final DuvidaMapper duvidaMapper;
    private final AulaService aulaService;
    private final ApoioService apoioService;

    public TemaService(TemaRepository temaRepository, DuvidaRepository duvidaRepository,
                       DuvidaMapper duvidaMapper, AulaService aulaService, ApoioService apoioService) {
        this.temaRepository = temaRepository;
        this.duvidaRepository = duvidaRepository;
        this.duvidaMapper = duvidaMapper;
        this.aulaService = aulaService;
        this.apoioService = apoioService;
    }

    public List<Tema> listar(Long aulaId, Usuario professor) {
        Aula aula = aulaService.buscarEVerificarAcesso(aulaId, professor);
        return temaRepository.findByAulaIdOrderByNome(aula.getId());
    }

    public Tema criar(Long aulaId, String nomeBruto, Usuario professor) {
        Aula aula = aulaService.buscarEVerificarAcesso(aulaId, professor);
        String nome = nomeBruto == null ? "" : nomeBruto.trim();
        if (nome.isEmpty() || nome.length() > 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O nome do tema deve ter de 1 a 60 caracteres.");
        }
        if (temaRepository.existsByAulaIdAndNomeIgnoreCase(aula.getId(), nome)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um tema com esse nome nesta aula.");
        }
        return temaRepository.save(new Tema(aula, nome));
    }

    @Transactional
    public DuvidaDTO mover(Long duvidaId, Long temaId, Usuario professor) {
        Duvida duvida = duvidaRepository.findById(duvidaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dúvida não encontrada."));
        aulaService.buscarEVerificarAcesso(duvida.getAula().getId(), professor);
        Tema tema = null;
        if (temaId != null) {
            tema = temaRepository.findByIdAndAulaId(temaId, duvida.getAula().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tema não encontrado."));
        }
        duvida.moverParaTema(tema);
        duvidaRepository.save(duvida);
        int apoios = apoioService.contarPorDuvida(List.of(duvidaId)).getOrDefault(duvidaId, 0);
        return duvidaMapper.toDTO(duvida, professor, apoios, false);
    }

    public List<GrupoTemaDTO> painel(Long aulaId, Usuario professor) {
        Aula aula = aulaService.buscarEVerificarAcesso(aulaId, professor);
        List<Duvida> publicadas = duvidaRepository.findByAulaId(aula.getId()).stream()
                .filter(d -> d.getStatus() == StatusDuvida.PUBLICADA)
                .toList();
        List<Long> ids = publicadas.stream().map(Duvida::getId).toList();
        Map<Long, Integer> totais = apoioService.contarPorDuvida(ids);

        Comparator<Duvida> ordem = Comparator.comparing((Duvida d) -> totais.getOrDefault(d.getId(), 0)).reversed()
                .thenComparing(Duvida::getCriadaEm);

        List<GrupoTemaDTO> grupos = new ArrayList<>();
        for (Tema tema : temaRepository.findByAulaIdOrderByNome(aula.getId())) {
            grupos.add(montarGrupo(tema.getId(), tema.getNome(),
                    publicadas.stream().filter(d -> d.getTema() != null && d.getTema().getId().equals(tema.getId())).toList(),
                    totais, ordem, professor));
        }
        grupos.add(montarGrupo(null, "Sem tema",
                publicadas.stream().filter(d -> d.getTema() == null).toList(),
                totais, ordem, professor));
        return grupos;
    }

    private GrupoTemaDTO montarGrupo(Long temaId, String nome, List<Duvida> duvidas,
                                     Map<Long, Integer> totais, Comparator<Duvida> ordem, Usuario professor) {
        List<DuvidaDTO> itens = duvidas.stream().sorted(ordem)
                .map(d -> duvidaMapper.toDTO(d, professor, totais.getOrDefault(d.getId(), 0), false))
                .toList();
        int apoios = duvidas.stream().mapToInt(d -> totais.getOrDefault(d.getId(), 0)).sum();
        return new GrupoTemaDTO(temaId, nome, duvidas.size(), apoios, itens);
    }
}