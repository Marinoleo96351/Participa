package br.edu.utfpr.participa.moderacao.dto;
import java.util.List;
public record TurmaModeracaoDTO(Long id, String nome, List<AulaModeracaoDTO> aulas) { }
