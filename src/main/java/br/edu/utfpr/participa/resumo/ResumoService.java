package br.edu.utfpr.participa.resumo;

import br.edu.utfpr.participa.aula.Aula;
import br.edu.utfpr.participa.aula.AulaRepository;
import br.edu.utfpr.participa.aula.SituacaoAula;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ResumoService {

    private final AulaRepository aulaRepository;
    private final ResumoAulaRepository resumoRepository;
    private final EnviadorEmail enviadorEmail;
    private final String urlBase;

    public ResumoService(AulaRepository aulaRepository, ResumoAulaRepository resumoRepository,
                         EnviadorEmail enviadorEmail,
                         @Value("${app.url-base:http://localhost:8080}") String urlBase) {
        this.aulaRepository = aulaRepository;
        this.resumoRepository = resumoRepository;
        this.enviadorEmail = enviadorEmail;
        this.urlBase = urlBase;
    }

    // Encerra as aulas com prazo vencido e gera o resumo uma única vez por aula.
    @Transactional
    public int processarPrazosVencidos() {
        int gerados = 0;
        for (Aula aula : aulaRepository.buscarComPrazoVencido(SituacaoAula.POS_AULA, Instant.now())) {
            aula.finalizar();
            aulaRepository.save(aula);
            if (!resumoRepository.existsByAulaId(aula.getId())) {
                ResumoAula resumo = resumoRepository.save(new ResumoAula(aula));
                avisar(aula, resumo);
                gerados++;
            }
        }
        return gerados;
    }

    private void avisar(Aula aula, ResumoAula resumo) {
        String link = urlBase + "/pages/professor/resumo.html?aulaId=" + aula.getId();
        // O e-mail leva só o endereço do resumo, nunca o texto das dúvidas.
        enviadorEmail.enviar(
                aula.getTurma().getProfessor().getEmail(),
                "Resumo da Aula " + aula.getNumero() + " pronto",
                "O resumo da aula está disponível em: " + link);
        resumo.marcarEmailEnviado(Instant.now());
        resumoRepository.save(resumo);
    }
}