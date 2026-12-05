package br.edu.utfpr.participa.resumo.dto;

import java.time.Instant;
import java.util.List;

public record ResumoDTO(
        String tipo,
        Instant prazo,
        Instant geradoEm,
        TotaisResumoDTO totais,
        List<TemaResumoDTO> temas,
        List<TermometroResumoDTO> termometros) {
}