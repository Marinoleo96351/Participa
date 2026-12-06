package br.edu.utfpr.participa.usuario;

import br.edu.utfpr.participa.aula.AulaMapper;
import br.edu.utfpr.participa.aula.AulaService;
import br.edu.utfpr.participa.aula.dto.AulaDTO;
import br.edu.utfpr.participa.turma.TurmaMapper;
import br.edu.utfpr.participa.turma.TurmaService;
import br.edu.utfpr.participa.turma.dto.TurmaDTO;
import br.edu.utfpr.participa.privacidade.ExclusaoContribuicoesDTO;
import br.edu.utfpr.participa.privacidade.PrivacidadeService;
import br.edu.utfpr.participa.usuario.dto.UsuarioDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/eu")
public class EuController {

    private final UsuarioMapper usuarioMapper;
    private final TurmaService turmaService;
    private final TurmaMapper turmaMapper;
    private final AulaService aulaService;
    private final AulaMapper aulaMapper;
    private final PrivacidadeService privacidadeService;

    public EuController(UsuarioMapper usuarioMapper, TurmaService turmaService, TurmaMapper turmaMapper,
                         AulaService aulaService, AulaMapper aulaMapper, PrivacidadeService privacidadeService) {
        this.usuarioMapper = usuarioMapper;
        this.turmaService = turmaService;
        this.turmaMapper = turmaMapper;
        this.aulaService = aulaService;
        this.aulaMapper = aulaMapper;
        this.privacidadeService = privacidadeService;
    }

    @GetMapping
    UsuarioDTO eu(@AuthenticationPrincipal ParticipaUserDetails principal) {
        return usuarioMapper.toDTO(principal.getUsuario());
    }

    @GetMapping("/turmas")
    List<TurmaDTO> turmas(@AuthenticationPrincipal ParticipaUserDetails principal) {
        Usuario usuario = principal.getUsuario();
        boolean doProfessor = usuario.getPerfil() == Perfil.PROFESSOR;
        return turmaService.listarDoUsuario(usuario).stream()
                .map(turma -> turmaMapper.toDTO(turma, doProfessor ? turmaService.contarEstudantes(turma) : null))
                .toList();
    }

    @GetMapping("/aula-atual")
    ResponseEntity<AulaDTO> aulaAtual(@AuthenticationPrincipal ParticipaUserDetails principal) {
        return aulaService.aulaAtual(principal.getUsuario())
                .map(aula -> ResponseEntity.ok(aulaMapper.toDTO(aula)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/aceite-termo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void aceitarTermo(@AuthenticationPrincipal ParticipaUserDetails principal) {
        privacidadeService.aceitarTermo(principal.getUsuario());
    }

    @PostMapping("/orientacao-vista")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void registrarOrientacaoVista(@AuthenticationPrincipal ParticipaUserDetails principal) {
        privacidadeService.registrarOrientacaoVista(principal.getUsuario());
    }

    @DeleteMapping("/turmas/{id}/contribuicoes")
    ExclusaoContribuicoesDTO excluirContribuicoes(@PathVariable Long id,
                                                   @AuthenticationPrincipal ParticipaUserDetails principal) {
        return new ExclusaoContribuicoesDTO(privacidadeService.excluirContribuicoes(id, principal.getUsuario()));
    }
}
