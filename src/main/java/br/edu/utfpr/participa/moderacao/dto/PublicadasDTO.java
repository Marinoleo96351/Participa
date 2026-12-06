package br.edu.utfpr.participa.moderacao.dto;
import br.edu.utfpr.participa.duvida.dto.DuvidaDTO;
import java.util.List;
public record PublicadasDTO(List<DuvidaDTO> duvidas, long ocultadas) { }
