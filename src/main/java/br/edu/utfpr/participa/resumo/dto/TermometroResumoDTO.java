package br.edu.utfpr.participa.resumo.dto;

public record TermometroResumoDTO(
        int numero,
        long entendi,
        long parcial,
        long naoEntendi,
        long respostas) {
}