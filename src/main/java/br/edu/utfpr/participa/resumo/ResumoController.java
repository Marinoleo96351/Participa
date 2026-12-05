package br.edu.utfpr.participa.resumo;

import br.edu.utfpr.participa.resumo.dto.ResumoDTO;
import br.edu.utfpr.participa.usuario.ParticipaUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ResumoController {

    private final ResumoQueryService resumoQueryService;

    public ResumoController(ResumoQueryService resumoQueryService) {
        this.resumoQueryService = resumoQueryService;
    }

    @GetMapping("/api/professor/aulas/{aulaId}/resumo")
    ResumoDTO resumo(@PathVariable Long aulaId, @AuthenticationPrincipal ParticipaUserDetails principal) {
        return resumoQueryService.resumo(aulaId, principal.getUsuario());
    }
}