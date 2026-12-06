package br.edu.utfpr.participa.resumo;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaRepository;
import br.edu.utfpr.participa.aula.SituacaoAula;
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
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ResumoApiTests {

    private static final String SENHA = "senha123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private MatriculaRepository matriculaRepository;
    @Autowired private AulaRepository aulaRepository;
    @Autowired private ResumoAulaRepository resumoRepository;
    @Autowired private ResumoService resumoService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void resumoEGeradoUmaUnicaVez_mesmoRodandoDuasVezes() {
        Aula aula = criarAulaComPrazoVencido("R1");

        resumoService.processarPrazosVencidos();
        resumoService.processarPrazosVencidos();

        assertEquals(SituacaoAula.ENCERRADA, aulaRepository.findById(aula.getId()).orElseThrow().getSituacao());
        assertTrue(resumoRepository.existsByAulaId(aula.getId()));
        assertEquals(1, resumoRepository.findAll().stream()
                .filter(r -> r.getAula().getId().equals(aula.getId())).count());
    }

    @Test
    void estudanteRecebe403NaRotaDoResumo() throws Exception {
        Aula aula = criarAulaComPrazoVencido("R2");
        Usuario estudante = matricular(aula.getTurma(), "estr2@alunos.utfpr.edu.br");
        MockHttpSession sessao = logarComo(estudante);

        mockMvc.perform(get("/api/professor/aulas/" + aula.getId() + "/resumo").session(sessao))
                .andExpect(status().isForbidden());
    }

    @Test
    void professorVeResumoFinalDepoisDoPrazo() throws Exception {
        Aula aula = criarAulaComPrazoVencido("R3");
        resumoService.processarPrazosVencidos();
        MockHttpSession sessao = logarComo(aula.getTurma().getProfessor());

        mockMvc.perform(get("/api/professor/aulas/" + aula.getId() + "/resumo").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("FINAL"))
                .andExpect(jsonPath("$.totais.duvidas").value(0));
    }

    private Aula criarAulaComPrazoVencido(String prefixo) {
        Usuario professor = usuarioRepository.save(new Usuario(
                "Professora", "prof" + prefixo + System.nanoTime() + "@utfpr.edu.br",
                passwordEncoder.encode(SENHA), Perfil.PROFESSOR));
        professor.registrarAceiteTermo(Instant.now());
        usuarioRepository.save(professor);
        Turma turma = turmaRepository.save(new Turma(
                "Turma " + prefixo, prefixo + (System.nanoTime() % 100000), professor,
                LocalDate.now().plusMonths(1)));
        Aula aula = new Aula(turma, 1, "Aula " + prefixo, LocalDate.now(), SituacaoAula.ABERTA);
        Instant agora = Instant.now();
        aula.encerrar(agora.minus(1, ChronoUnit.HOURS), agora.minus(2, ChronoUnit.HOURS));
        return aulaRepository.save(aula);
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