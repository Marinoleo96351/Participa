package br.edu.utfpr.participa.duvida.dto;

import java.time.Instant;
import java.util.List;

public record HistoricoDTO(
        long duvidasEnviadas,
        long apoiosDados,
        long termometrosRespondidos,
        List<ItemHistoricoDTO> duvidas) {

    public record ItemHistoricoDTO(
            String texto,
            boolean anonima,
            Integer aulaNumero,
            Instant criadaEm,
            long apoios) {
    }
}