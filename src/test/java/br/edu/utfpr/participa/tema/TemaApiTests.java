package br.edu.utfpr.participa.tema;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaRepository;
import br.edu.utfpr.participa.aula.SituacaoAula;
import br.edu.utfpr.participa.duvida.Apoio;
import br.edu.utfpr.participa.duvida.ApoioRepository;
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
class TemaApiTests {

    private static final String SENHA = "senha123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private MatriculaRepository matriculaRepository;
    @Autowired private AulaRepository aulaRepository;
    @Autowired private DuvidaRepository duvidaRepository;
    @Autowired private ApoioRepository apoioRepository;
    @Autowired private TemaRepository temaRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void estudanteRecebe403NoPainel() throws Exception {
        Usuario professor = criarProfessor();
        Aula aula = criarAula(professor, "A1");
        Usuario estudante = matricular(aula.getTurma(), "est1@alunos.utfpr.edu.br");
        MockHttpSession sessao = logarComo(estudante);

        mockMvc.perform(get("/api/professor/aulas/" + aula.getId() + "/painel").session(sessao))
                .andExpect(status().isForbidden());
    }

    @Test
    void contagensFicamCertasDepoisDeMoverUmaDuvida() throws Exception {
        Usuario professor = criarProfessor();
        Aula aula = criarAula(professor, "A2");
        Usuario autor = matricular(aula.getTurma(), "autor2@alunos.utfpr.edu.br");
        Usuario apoiador = matricular(aula.getTurma(), "apoiador2@alunos.utfpr.edu.br");
        Duvida duvida = duvidaRepository.save(
                new Duvida(aula, autor, true, "Como funciona a rotação?", StatusDuvida.PUBLICADA, false));
        apoioRepository.save(new Apoio(duvida, apoiador));
        Tema tema = temaRepository.save(new Tema(aula, "Árvores AVL"));
        MockHttpSession sessao = logarComo(professor);

        // antes: tudo em "Sem tema" (último grupo)
        mockMvc.perform(get("/api/professor/aulas/" + aula.getId() + "/painel").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Árvores AVL"))
                .andExpect(jsonPath("$[0].duvidas").value(0))
                .andExpect(jsonPath("$[1].nome").value("Sem tema"))
                .andExpect(jsonPath("$[1].duvidas").value(1))
                .andExpect(jsonPath("$[1].apoios").value(1));

        mockMvc.perform(patch("/api/professor/duvidas/" + duvida.getId() + "/tema")
                        .session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temaId\":" + tema.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temaId").value(tema.getId()));

        // depois: o tema tem 1 dúvida e 1 apoio; "Sem tema" zera
        mockMvc.perform(get("/api/professor/aulas/" + aula.getId() + "/painel").session(sessao))
                .andExpect(jsonPath("$[0].duvidas").value(1))
                .andExpect(jsonPath("$[0].apoios").value(1))
                .andExpect(jsonPath("$[1].nome").value("Sem tema"))
                .andExpect(jsonPath("$[1].duvidas").value(0))
                .andExpect(jsonPath("$[1].apoios").value(0));
    }

    @Test
    void temaDeOutraAula_eRecusadoAoMover() throws Exception {
        Usuario professor = criarProfessor();
        Aula aula = criarAula(professor, "A3");
        Aula outra = criarAula(professor, "A4");
        Usuario autor = matricular(aula.getTurma(), "autor3@alunos.utfpr.edu.br");
        Duvida duvida = duvidaRepository.save(
                new Duvida(aula, autor, true, "Dúvida de teste.", StatusDuvida.PUBLICADA, false));
        Tema temaDeOutra = temaRepository.save(new Tema(outra, "Outro tema"));
        MockHttpSession sessao = logarComo(professor);

        mockMvc.perform(patch("/api/professor/duvidas/" + duvida.getId() + "/tema")
                        .session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temaId\":" + temaDeOutra.getId() + "}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void temaRepetidoNaMesmaAula_devolve409() throws Exception {
        Usuario professor = criarProfessor();
        Aula aula = criarAula(professor, "A5");
        MockHttpSession sessao = logarComo(professor);
        String corpo = "{\"nome\":\"Complexidade\"}";

        mockMvc.perform(post("/api/professor/aulas/" + aula.getId() + "/temas")
                        .session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/professor/aulas/" + aula.getId() + "/temas")
                        .session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
    }

    private Usuario criarProfessor() {
        Usuario professor = usuarioRepository.save(new Usuario(
                "Professora", "prof" + System.nanoTime() + "@utfpr.edu.br",
                passwordEncoder.encode(SENHA), Perfil.PROFESSOR));
        professor.registrarAceiteTermo(Instant.now());
        return usuarioRepository.save(professor);
    }

    private Aula criarAula(Usuario professor, String prefixo) {
        Turma turma = turmaRepository.save(new Turma(
                "Turma " + prefixo, prefixo + (System.nanoTime() % 100000), professor,
                LocalDate.now().plusMonths(1)));
        return aulaRepository.save(new Aula(turma, 1, "Aula " + prefixo, LocalDate.now(), SituacaoAula.ABERTA));
    }

    private Usuario matricular(Turma turma, String email) {
        Usuario estudante = usuarioRepository.save(new Usuario(
                "Estudante", email, passwordEncoder.encode(SENHA), Perfil.ESTUDANTE));
        estudante.registrarAceiteTermo(Instant.now());
        usuarioRepository.save(estudante);
        matriculaRepository.save(new Matricula(turma, estudante));
        return estudante;
    }

    private MockHttpSession logarComo(Usuario usuario) throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        String corpo = objectMapper.writeValueAsString(new LoginTeste(usuario.getEmail(), SENHA));
        mockMvc.perform(post("/api/auth/login")
                        .session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());
        return sessao;
    }

    private record LoginTeste(String email, String senha) {
    }
}