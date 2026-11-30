package br.edu.utfpr.participa.duvida;

import br.edu.utfpr.participa.aula.dto.ParticipacaoDTO;
import br.edu.utfpr.participa.duvida.dto.HistoricoDTO;
import br.edu.utfpr.participa.usuario.ParticipaUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ParticipacaoController {

    private final ParticipacaoService participacaoService;

    public ParticipacaoController(ParticipacaoService participacaoService) {
        this.participacaoService = participacaoService;
    }

    // Só PROFESSOR (a regra por caminho /api/professor/** já está no SecurityConfig).
    @GetMapping("/api/professor/aulas/{aulaId}/participacao")
    ParticipacaoDTO participacao(@PathVariable Long aulaId,
                                 @AuthenticationPrincipal ParticipaUserDetails principal) {
        return participacaoService.participacao(aulaId, principal.getUsuario());
    }

    // Histórico do próprio usuário logado naquela turma.
    @GetMapping("/api/eu/turmas/{turmaId}/historico")
    HistoricoDTO historico(@PathVariable Long turmaId,
                           @AuthenticationPrincipal ParticipaUserDetails principal) {
        return participacaoService.historico(turmaId, principal.getUsuario());
    }
}