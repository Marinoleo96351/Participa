package br.edu.utfpr.participa.tema;

import br.edu.utfpr.participa.duvida.dto.DuvidaDTO;
import br.edu.utfpr.participa.tema.dto.CriarTemaRequest;
import br.edu.utfpr.participa.tema.dto.GrupoTemaDTO;
import br.edu.utfpr.participa.tema.dto.MoverDuvidaRequest;
import br.edu.utfpr.participa.tema.dto.TemaDTO;
import br.edu.utfpr.participa.usuario.ParticipaUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TemaController {

    private final TemaService temaService;

    public TemaController(TemaService temaService) {
        this.temaService = temaService;
    }

    @GetMapping("/api/professor/aulas/{aulaId}/temas")
    List<TemaDTO> listar(@PathVariable Long aulaId, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return temaService.listar(aulaId, principal.getUsuario()).stream()
                .map(t -> new TemaDTO(t.getId(), t.getNome()))
                .toList();
    }

    @PostMapping("/api/professor/aulas/{aulaId}/temas")
    @ResponseStatus(HttpStatus.CREATED)
    TemaDTO criar(@PathVariable Long aulaId, @RequestBody CriarTemaRequest requisicao,
                  @AuthenticationPrincipal ParticipaUserDetails principal) {
        Tema tema = temaService.criar(aulaId, requisicao.nome(), principal.getUsuario());
        return new TemaDTO(tema.getId(), tema.getNome());
    }

    @PatchMapping("/api/professor/duvidas/{duvidaId}/tema")
    DuvidaDTO mover(@PathVariable Long duvidaId, @RequestBody MoverDuvidaRequest requisicao,
                    @AuthenticationPrincipal ParticipaUserDetails principal) {
        return temaService.mover(duvidaId, requisicao.temaId(), principal.getUsuario());
    }

    @GetMapping("/api/professor/aulas/{aulaId}/painel")
    List<GrupoTemaDTO> painel(@PathVariable Long aulaId, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return temaService.painel(aulaId, principal.getUsuario());
    }
}