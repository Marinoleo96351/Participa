package br.edu.utfpr.participa.privacidade;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RetencaoPrivacidadeAgendada {

    private final PrivacidadeService privacidadeService;

    public RetencaoPrivacidadeAgendada(PrivacidadeService privacidadeService) {
        this.privacidadeService = privacidadeService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "America/Sao_Paulo")
    public void apagarDadosVencidos() {
        privacidadeService.apagarDadosDeTurmasVencidas();
    }
}
