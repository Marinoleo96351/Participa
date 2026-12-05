package br.edu.utfpr.participa.resumo;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaService;
import br.edu.utfpr.participa.aula.SituacaoAula;
import br.edu.utfpr.participa.duvida.ApoioService;
import br.edu.utfpr.participa.duvida.Duvida;
import br.edu.utfpr.participa.duvida.DuvidaRepository;
import br.edu.utfpr.participa.duvida.StatusDuvida;
import br.edu.utfpr.participa.resumo.dto.ResumoDTO;
import br.edu.utfpr.participa.resumo.dto.TemaResumoDTO;
import br.edu.utfpr.participa.resumo.dto.TermometroResumoDTO;
import br.edu.utfpr.participa.resumo.dto.TotaisResumoDTO;
import br.edu.utfpr.participa.tema.Tema;
import br.edu.utfpr.participa.tema.TemaRepository;
import br.edu.utfpr.participa.termometro.TermometroService;
import br.edu.utfpr.participa.termometro.dto.ResultadoTermometroDTO;
import br.edu.utfpr.participa.usuario.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ResumoQueryService {

    private final AulaService aulaService;
    private final DuvidaRepository duvidaRepository;
    private final ApoioService apoioService;
    private final TemaRepository temaRepository;
    private final TermometroService termometroService;
    private final ResumoAulaRepository resumoRepository;

    public ResumoQueryService(AulaService aulaService, DuvidaRepository duvidaRepository,
                              ApoioService apoioService, TemaRepository temaRepository,
                              TermometroService termometroService, ResumoAulaRepository resumoRepository) {
        this.aulaService = aulaService;
        this.duvidaRepository = duvidaRepository;
        this.apoioService = apoioService;
        this.temaRepository = temaRepository;
        this.termometroService = termometroService;
        this.resumoRepository = resumoRepository;
    }

    @Transactional(readOnly = true)
    public ResumoDTO resumo(Long aulaId, Usuario professor) {
        Aula aula = aulaService.buscarEVerificarAcesso(aulaId, professor);

        List<Duvida> publicadas = duvidaRepository.findByAulaId(aula.getId()).stream()
                .filter(d -> d.getStatus() == StatusDuvida.PUBLICADA)
                .toList();
        Map<Long, Integer> apoios = apoioService.contarPorDuvida(publicadas.stream().map(Duvida::getId).toList());

        long totalApoios = apoios.values().stream().mapToLong(Integer::longValue).sum();
        long posAula = publicadas.stream().filter(Duvida::isPosAula).count();
        TotaisResumoDTO totais = new TotaisResumoDTO(publicadas.size(), totalApoios, posAula);

        List<TemaResumoDTO> temas = new ArrayList<>();
        for (Tema tema : temaRepository.findByAulaIdOrderByNome(aula.getId())) {
            List<Duvida> doTema = publicadas.stream()
                    .filter(d -> d.getTema() != null && d.getTema().getId().equals(tema.getId()))
                    .toList();
            temas.add(montarTema(tema.getNome(), doTema, apoios));
        }
        temas.add(montarTema("Sem tema",
                publicadas.stream().filter(d -> d.getTema() == null).toList(), apoios));

        List<TermometroResumoDTO> termometros = termometroService.listarDaAula(aula.getId()).stream()
                .map(t -> {
                    ResultadoTermometroDTO r = termometroService.resultado(t);
                    return new TermometroResumoDTO(t.getNumero(), r.entendi(), r.parcial(), r.naoEntendi(), r.respostas());
                })
                .toList();

        boolean ehFinal = aula.getSituacao() == SituacaoAula.ENCERRADA;
        var geradoEm = resumoRepository.findByAulaId(aula.getId()).map(ResumoAula::getGeradoEm).orElse(null);
        return new ResumoDTO(ehFinal ? "FINAL" : "PREVIA", aula.getPrazoPosAula(), geradoEm,
                totais, temas, termometros);
    }

    private TemaResumoDTO montarTema(String nome, List<Duvida> duvidas, Map<Long, Integer> apoios) {
        int soma = duvidas.stream().mapToInt(d -> apoios.getOrDefault(d.getId(), 0)).sum();
        return new TemaResumoDTO(nome, duvidas.size(), soma);
    }
}
