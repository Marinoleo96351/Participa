package br.edu.utfpr.participa.resumo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile({"local", "test"})
public class EnviadorEmailLog implements EnviadorEmail {

    private static final Logger LOG = LoggerFactory.getLogger(EnviadorEmailLog.class);

    @Override
    public void enviar(String destinatario, String assunto, String corpo) {
        LOG.info("E-mail (simulado) para {} | assunto: {} | {}", destinatario, assunto, corpo);
    }
}