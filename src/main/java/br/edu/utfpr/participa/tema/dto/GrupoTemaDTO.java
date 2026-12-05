package br.edu.utfpr.participa.tema.dto;

import br.edu.utfpr.participa.duvida.dto.DuvidaDTO;

import java.util.List;

public record GrupoTemaDTO(
        Long temaId,
        String nome,
        int duvidas,
        int apoios,
        List<DuvidaDTO> itens) {
}