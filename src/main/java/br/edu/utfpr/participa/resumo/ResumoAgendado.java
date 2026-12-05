package br.edu.utfpr.participa.resumo;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ResumoAgendado {

    private final ResumoService resumoService;

    public ResumoAgendado(ResumoService resumoService) {
        this.resumoService = resumoService;
    }

    @Scheduled(fixedDelay = 60_000)
    public void executar() {
        resumoService.processarPrazosVencidos();
    }
}