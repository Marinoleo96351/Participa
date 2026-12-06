package br.edu.utfpr.participa.moderacao;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaRepository;
import br.edu.utfpr.participa.aula.SituacaoAula;
import br.edu.utfpr.participa.duvida.Duvida;
import br.edu.utfpr.participa.duvida.DuvidaRepository;
import br.edu.utfpr.participa.duvida.StatusDuvida;
import br.edu.utfpr.participa.turma.Matricula;
import br.edu.utfpr.participa.turma.MatriculaRepository;
import br.edu.utfpr.participa.turma.Turma;
import br.edu.utfpr.participa.turma.TurmaRepository;
import br.edu.utfpr.participa.usuario.Perfil;
import br.edu.utfpr.participa.usuario.Usuario;
import br.edu.utfpr.participa.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ModeracaoApiTests {

    private static final String SENHA = "senha123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private AulaRepository aulaRepository;
    @Autowired private MatriculaRepository matriculaRepository;
    @Autowired private DuvidaRepository duvidaRepository;
    @Autowired private TurmaMonitorRepository monitorRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void termoEmMaiusculasReteveDuvidaSemExporTermoNaRespostaNormalNemAutorAnonimo() throws Exception {
        Aula aula = criarAula();
        Usuario estudante = criarUsuario("Estudante", Perfil.ESTUDANTE);
        matriculaRepository.save(new Matricula(aula.getTurma(), estudante));
        MockHttpSession sessaoEstudante = logarComo(estudante);

        mockMvc.perform(post("/api/aulas/" + aula.getId() + "/duvidas").session(sessaoEstudante).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Isso foi IDIOTA\",\"anonima\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.termoRetido").doesNotExist());

        MockHttpSession sessaoProfessor = logarComo(aula.getTurma().getProfessor());
        mockMvc.perform(get("/api/moderacao/aulas/" + aula.getId() + "/pendentes").session(sessaoProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].termoRetido").value("idiota"))
                .andExpect(jsonPath("$[0].anonima").value(true))
                .andExpect(jsonPath("$[0].autorNome").doesNotExist());
    }

    @Test
    void monitorSemVinculoNaTurmaRecebe403() throws Exception {
        Aula aula = criarAula();
        Usuario monitor = criarUsuario("Monitor", Perfil.MONITOR);
        Duvida duvida = duvidaRepository.save(new Duvida(aula, criarUsuario("Autor", Perfil.ESTUDANTE), true,
                "Dúvida retida", StatusDuvida.PENDENTE, false));
        MockHttpSession sessaoMonitor = logarComo(monitor);

        mockMvc.perform(get("/api/moderacao/aulas/" + aula.getId() + "/pendentes").session(sessaoMonitor))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/moderacao/duvidas/" + duvida.getId() + "/publicar")
                        .session(sessaoMonitor).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void monitorVinculadoPodeOcultarDuvidaPublicadaEAnonima() throws Exception {
        Aula aula = criarAula();
        Usuario monitor = criarUsuario("Monitor", Perfil.MONITOR);
        monitorRepository.save(new TurmaMonitor(aula.getTurma(), monitor));
        Duvida duvida = duvidaRepository.save(new Duvida(aula, criarUsuario("Autor", Perfil.ESTUDANTE), true,
                "Dúvida publicada", StatusDuvida.PUBLICADA, false));
        MockHttpSession sessaoMonitor = logarComo(monitor);

        mockMvc.perform(patch("/api/moderacao/duvidas/" + duvida.getId() + "/ocultar")
                        .session(sessaoMonitor).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OCULTA"))
                .andExpect(jsonPath("$.autorNome").doesNotExist());
        mockMvc.perform(get("/api/moderacao/aulas/" + aula.getId() + "/publicadas").session(sessaoMonitor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duvidas.length()").value(0))
                .andExpect(jsonPath("$.ocultadas").value(1));
    }

    @Test
    void professorPromoveEstudanteExistenteAMonitorAoAdicionar() throws Exception {
        Aula aula = criarAula();
        Turma turma = aula.getTurma();
        String emailEstudante = "estudante" + System.nanoTime() + "@alunos.utfpr.edu.br";
        String corpoCadastro = objectMapper.writeValueAsString(
                new CadastroTeste("Estudante Monitor", emailEstudante, SENHA, "ESTUDANTE"));
        mockMvc.perform(post("/api/auth/cadastro").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpoCadastro))
                .andExpect(status().isCreated());

        MockHttpSession sessaoProfessor = logarComo(turma.getProfessor());
        String corpoMonitor = objectMapper.writeValueAsString(new AdicionarMonitorTeste(emailEstudante));
        mockMvc.perform(post("/api/professor/turmas/" + turma.getId() + "/monitores")
                        .session(sessaoProfessor).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpoMonitor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(emailEstudante));

        Usuario promovido = usuarioRepository.findByEmailIgnoreCase(emailEstudante).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(promovido.getPerfil()).isEqualTo(Perfil.MONITOR);
        org.assertj.core.api.Assertions.assertThat(
                monitorRepository.existsByTurma_IdAndMonitor_Id(turma.getId(), promovido.getId())).isTrue();
    }

    @Test
    void professorNaoPodeAdicionarOutroProfessorComoMonitor() throws Exception {
        Aula aula = criarAula();
        Turma turma = aula.getTurma();
        Usuario outroProfessor = criarUsuario("Outro Professor", Perfil.PROFESSOR);
        MockHttpSession sessaoProfessor = logarComo(turma.getProfessor());

        String corpoMonitor = objectMapper.writeValueAsString(new AdicionarMonitorTeste(outroProfessor.getEmail()));
        mockMvc.perform(post("/api/professor/turmas/" + turma.getId() + "/monitores")
                        .session(sessaoProfessor).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpoMonitor))
                .andExpect(status().isBadRequest());
    }

    private Aula criarAula() {
        Usuario professor = criarUsuario("Professor", Perfil.PROFESSOR);
        Turma turma = turmaRepository.save(new Turma("Turma de teste", codigoUnico(), professor,
                LocalDate.now().plusMonths(1)));
        return aulaRepository.save(new Aula(turma, 1, "Aula de teste", LocalDate.now(), SituacaoAula.ABERTA));
    }

    private Usuario criarUsuario(String nome, Perfil perfil) {
        Usuario usuario = new Usuario(nome, (nome + System.nanoTime()) + "@utfpr.edu.br",
                passwordEncoder.encode(SENHA), perfil);
        usuario.registrarAceiteTermo(Instant.now());
        return usuarioRepository.save(usuario);
    }

    private String codigoUnico() {
        return "U" + (System.nanoTime() % 100000);
    }

    private MockHttpSession logarComo(Usuario usuario) throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        String corpo = objectMapper.writeValueAsString(new LoginTeste(usuario.getEmail(), SENHA));
        mockMvc.perform(post("/api/auth/login").session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());
        return sessao;
    }

    private record LoginTeste(String email, String senha) { }

    private record CadastroTeste(String nome, String email, String senha, String perfil) { }

    private record AdicionarMonitorTeste(String email) { }
}
