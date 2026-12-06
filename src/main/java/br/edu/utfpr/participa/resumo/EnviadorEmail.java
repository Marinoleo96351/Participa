package br.edu.utfpr.participa.resumo;

public interface EnviadorEmail {

    void enviar(String destinatario, String assunto, String corpo);
}