package br.edu.utfpr.participa.moderacao;

import br.edu.utfpr.participa.duvida.dto.DuvidaDTO;
import br.edu.utfpr.participa.moderacao.dto.AdicionarMonitorRequest;
import br.edu.utfpr.participa.moderacao.dto.CriarTermoRequest;
import br.edu.utfpr.participa.moderacao.dto.MonitorDTO;
import br.edu.utfpr.participa.moderacao.dto.PublicadasDTO;
import br.edu.utfpr.participa.moderacao.dto.TermoDTO;
import br.edu.utfpr.participa.moderacao.dto.TurmaModeracaoDTO;
import br.edu.utfpr.participa.usuario.ParticipaUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ModeracaoController {
    private final ModeracaoService service;

    public ModeracaoController(ModeracaoService service) { this.service = service; }

    @GetMapping("/api/moderacao/turmas")
    List<TurmaModeracaoDTO> turmas(@AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.listarTurmas(principal.getUsuario());
    }

    @GetMapping("/api/moderacao/pendentes/contagem")
    long contarPendentes(@AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.contarPendentes(principal.getUsuario());
    }

    @GetMapping("/api/moderacao/aulas/{id}/pendentes")
    List<DuvidaDTO> pendentes(@PathVariable Long id, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.listarPendentes(id, principal.getUsuario());
    }

    @GetMapping("/api/moderacao/aulas/{id}/publicadas")
    PublicadasDTO publicadas(@PathVariable Long id, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.listarPublicadas(id, principal.getUsuario());
    }

    @PatchMapping("/api/moderacao/duvidas/{id}/publicar")
    DuvidaDTO publicar(@PathVariable Long id, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.publicar(id, principal.getUsuario());
    }

    @PatchMapping("/api/moderacao/duvidas/{id}/ocultar")
    DuvidaDTO ocultar(@PathVariable Long id, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.ocultar(id, principal.getUsuario());
    }

    @GetMapping("/api/moderacao/termos")
    List<TermoDTO> termos() { return service.listarTermos(); }

    @PostMapping("/api/moderacao/termos")
    @ResponseStatus(HttpStatus.CREATED)
    TermoDTO adicionarTermo(@RequestBody CriarTermoRequest request) {
        return service.adicionarTermo(request.termo());
    }

    @DeleteMapping("/api/moderacao/termos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerTermo(@PathVariable Long id) { service.removerTermo(id); }

    @GetMapping("/api/professor/turmas/{id}/monitores")
    List<MonitorDTO> monitores(@PathVariable Long id, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.listarMonitores(id, principal.getUsuario());
    }

    @PostMapping("/api/professor/turmas/{id}/monitores")
    @ResponseStatus(HttpStatus.CREATED)
    MonitorDTO adicionarMonitor(@PathVariable Long id, @RequestBody AdicionarMonitorRequest request,
                                @AuthenticationPrincipal ParticipaUserDetails principal) {
        return service.adicionarMonitor(id, request.email(), principal.getUsuario());
    }

    @DeleteMapping("/api/professor/turmas/{id}/monitores/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerMonitor(@PathVariable Long id, @PathVariable Long usuarioId,
                        @AuthenticationPrincipal ParticipaUserDetails principal) {
        service.removerMonitor(id, usuarioId, principal.getUsuario());
    }
}
