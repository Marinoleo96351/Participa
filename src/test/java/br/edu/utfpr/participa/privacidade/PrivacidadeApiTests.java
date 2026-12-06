package br.edu.utfpr.participa.privacidade;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaRepository;
import br.edu.utfpr.participa.aula.SituacaoAula;
import br.edu.utfpr.participa.duvida.Apoio;
import br.edu.utfpr.participa.duvida.ApoioRepository;
import br.edu.utfpr.participa.duvida.Duvida;
import br.edu.utfpr.participa.duvida.DuvidaRepository;
import br.edu.utfpr.participa.duvida.StatusDuvida;
import br.edu.utfpr.participa.termometro.OpcaoResposta;
import br.edu.utfpr.participa.termometro.RespostaTermometro;
import br.edu.utfpr.participa.termometro.RespostaTermometroRepository;
import br.edu.utfpr.participa.termometro.Termometro;
import br.edu.utfpr.participa.termometro.TermometroRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PrivacidadeApiTests {

    private static final String SENHA = "senha123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private MatriculaRepository matriculaRepository;
    @Autowired private AulaRepository aulaRepository;
    @Autowired private DuvidaRepository duvidaRepository;
    @Autowired private ApoioRepository apoioRepository;
    @Autowired private TermometroRepository termometroRepository;
    @Autowired private RespostaTermometroRepository respostaTermometroRepository;
    @Autowired private ParticipacaoAgregadaRepository participacaoAgregadaRepository;
    @Autowired private PrivacidadeService privacidadeService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void semAceiteBloqueiaApis_eAceiteLiberaEPermaneceIdempotente() throws Exception {
        Usuario estudante = usuario("Estudante", Perfil.ESTUDANTE, emailEstudante(), false);
        MockHttpSession sessao = logarComo(estudante);

        mockMvc.perform(get("/api/eu").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aceiteTermo").value(false));

        mockMvc.perform(get("/api/eu/turmas").session(sessao))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro").value("aceite-pendente"));

        mockMvc.perform(post("/api/eu/aceite-termo").session(sessao).with(csrf()))
                .andExpect(status().isNoContent());
        Instant primeiroAceite = usuarioRepository.findById(estudante.getId()).orElseThrow().getAceiteTermoEm();

        mockMvc.perform(get("/api/eu").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aceiteTermo").value(true));
        mockMvc.perform(get("/api/eu/turmas").session(sessao))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/eu/aceite-termo").session(sessao).with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(usuarioRepository.findById(estudante.getId()).orElseThrow().getAceiteTermoEm())
                .isEqualTo(primeiroAceite);
    }

    @Test
    void orientacaoVistaRegistraUmaUnicaVez() throws Exception {
        Usuario estudante = usuario("Estudante", Perfil.ESTUDANTE, emailEstudante(), true);
        MockHttpSession sessao = logarComo(estudante);

        mockMvc.perform(post("/api/eu/orientacao-vista").session(sessao).with(csrf()))
                .andExpect(status().isNoContent());
        Instant primeiroRegistro = usuarioRepository.findById(estudante.getId()).orElseThrow().getOrientacaoVistaEm();
        assertThat(primeiroRegistro).isNotNull();

        mockMvc.perform(post("/api/eu/orientacao-vista").session(sessao).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/eu").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orientacaoVista").value(true));

        assertThat(usuarioRepository.findById(estudante.getId()).orElseThrow().getOrientacaoVistaEm())
                .isEqualTo(primeiroRegistro);
    }

    @Test
    void excluirContribuicoesApagaSoDoUsuarioENaTurmaEscolhida() throws Exception {
        Usuario professor = usuario("Professor", Perfil.PROFESSOR, emailProfessor(), true);
        Usuario estudante = usuario("Estudante", Perfil.ESTUDANTE, emailEstudante(), true);
        Usuario colega = usuario("Colega", Perfil.ESTUDANTE, emailEstudante(), true);
        Turma turma = turma(professor, LocalDate.now().plusMonths(1));
        Turma outraTurma = turma(professor, LocalDate.now().plusMonths(2));
        matricular(turma, estudante);
        matricular(turma, colega);
        matricular(outraTurma, estudante);
        Aula aula = aula(turma);
        Aula aulaOutraTurma = aula(outraTurma);

        Duvida propria = duvida(aula, estudante);
        Duvida daColega = duvida(aula, colega);
        Duvida propriaEmOutraTurma = duvida(aulaOutraTurma, estudante);
        Termometro termometro = termometroRepository.save(new Termometro(aula, 1, 60));
        Termometro outroTermometro = termometroRepository.save(new Termometro(aulaOutraTurma, 1, 60));
        respostaTermometroRepository.save(new RespostaTermometro(termometro, estudante, OpcaoResposta.ENTENDI));
        respostaTermometroRepository.save(new RespostaTermometro(termometro, colega, OpcaoResposta.PARCIAL));
        respostaTermometroRepository.save(new RespostaTermometro(outroTermometro, estudante, OpcaoResposta.NAO_ENTENDI));
        apoioRepository.save(new Apoio(propria, colega));
        apoioRepository.save(new Apoio(daColega, estudante));
        apoioRepository.save(new Apoio(daColega, colega));
        apoioRepository.save(new Apoio(propriaEmOutraTurma, colega));
        MockHttpSession sessao = logarComo(estudante);

        mockMvc.perform(delete("/api/eu/turmas/" + turma.getId() + "/contribuicoes")
                        .session(sessao).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duvidasApagadas").value(1));

        assertThat(duvidaRepository.findById(propria.getId())).isEmpty();
        assertThat(duvidaRepository.findById(daColega.getId())).isPresent();
        assertThat(duvidaRepository.findById(propriaEmOutraTurma.getId())).isPresent();
        assertThat(apoioRepository.countById_DuvidaIdAndId_UsuarioId(propria.getId(), colega.getId())).isZero();
        assertThat(apoioRepository.countById_DuvidaIdAndId_UsuarioId(daColega.getId(), estudante.getId())).isZero();
        assertThat(apoioRepository.countById_DuvidaIdAndId_UsuarioId(daColega.getId(), colega.getId())).isEqualTo(1);
        assertThat(apoioRepository.countById_DuvidaIdAndId_UsuarioId(propriaEmOutraTurma.getId(), colega.getId())).isEqualTo(1);
        assertThat(respostaTermometroRepository.existsById_TermometroIdAndId_UsuarioId(termometro.getId(), estudante.getId())).isFalse();
        assertThat(respostaTermometroRepository.existsById_TermometroIdAndId_UsuarioId(termometro.getId(), colega.getId())).isTrue();
        assertThat(respostaTermometroRepository.existsById_TermometroIdAndId_UsuarioId(outroTermometro.getId(), estudante.getId())).isTrue();
    }

    @Test
    void retencaoAgregaEApagaUmaUnicaVez() {
        Usuario professor = usuario("Professor", Perfil.PROFESSOR, emailProfessor(), true);
        Usuario estudante = usuario("Estudante", Perfil.ESTUDANTE, emailEstudante(), true);
        Usuario colega = usuario("Colega", Perfil.ESTUDANTE, emailEstudante(), true);
        LocalDate hoje = LocalDate.now();
        Turma turma = turma(professor, hoje.minusDays(1));
        Turma turmaComFimHoje = turma(professor, hoje);
        matricular(turma, estudante);
        matricular(turma, colega);
        Aula aula = aula(turma);
        Duvida primeira = duvida(aula, estudante);
        Duvida segunda = duvida(aula, colega);
        Termometro termometro = termometroRepository.save(new Termometro(aula, 1, 60));
        respostaTermometroRepository.save(new RespostaTermometro(termometro, estudante, OpcaoResposta.ENTENDI));
        respostaTermometroRepository.save(new RespostaTermometro(termometro, colega, OpcaoResposta.PARCIAL));
        apoioRepository.save(new Apoio(primeira, colega));

        assertThat(privacidadeService.apagarDadosDeTurmasVencidas()).isEqualTo(1);
        assertThat(privacidadeService.apagarDadosDeTurmasVencidas()).isZero();

        ParticipacaoAgregada agregado = participacaoAgregadaRepository.findById(turma.getId()).orElseThrow();
        assertThat(agregado.getTotalDuvidas()).isEqualTo(2);
        assertThat(agregado.getTotalApoios()).isEqualTo(1);
        assertThat(agregado.getTotalRespostas()).isEqualTo(2);
        assertThat(duvidaRepository.findById(primeira.getId())).isEmpty();
        assertThat(duvidaRepository.findById(segunda.getId())).isEmpty();
        assertThat(respostaTermometroRepository.count()).isZero();
        assertThat(turmaRepository.findById(turma.getId()).orElseThrow().getDadosApagadosEm()).isNotNull();
        assertThat(turmaRepository.findById(turmaComFimHoje.getId()).orElseThrow().getDadosApagadosEm()).isNull();
    }

    private Usuario usuario(String nome, Perfil perfil, String email, boolean aceitouTermo) {
        Usuario usuario = new Usuario(nome, email, passwordEncoder.encode(SENHA), perfil);
        if (aceitouTermo) usuario.registrarAceiteTermo(Instant.now());
        return usuarioRepository.save(usuario);
    }

    private Turma turma(Usuario professor, LocalDate fimSemestre) {
        return turmaRepository.save(new Turma("Turma de teste", codigoUnico(), professor, fimSemestre));
    }

    private Aula aula(Turma turma) {
        return aulaRepository.save(new Aula(turma, 1, "Aula de teste", LocalDate.now(), SituacaoAula.ABERTA));
    }

    private void matricular(Turma turma, Usuario estudante) {
        matriculaRepository.save(new Matricula(turma, estudante));
    }

    private Duvida duvida(Aula aula, Usuario autor) {
        return duvidaRepository.save(new Duvida(aula, autor, true, "Dúvida de teste.", StatusDuvida.PUBLICADA, false));
    }

    private MockHttpSession logarComo(Usuario usuario) throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        String corpo = objectMapper.writeValueAsString(new LoginTeste(usuario.getEmail(), SENHA));
        mockMvc.perform(post("/api/auth/login").session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());
        return sessao;
    }

    private String codigoUnico() {
        return "T" + (System.nanoTime() % 100000);
    }

    private String emailEstudante() {
        return "estudante" + System.nanoTime() + "@alunos.utfpr.edu.br";
    }

    private String emailProfessor() {
        return "professor" + System.nanoTime() + "@utfpr.edu.br";
    }

    private record LoginTeste(String email, String senha) {
    }
}
