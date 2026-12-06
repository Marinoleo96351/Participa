package br.edu.utfpr.participa.aula;

import br.edu.utfpr.participa.aula.dto.AulaDTO;
import br.edu.utfpr.participa.resumo.ResumoAula;
import br.edu.utfpr.participa.resumo.ResumoAulaRepository;
import org.springframework.stereotype.Component;

@Component
public class AulaMapper {

    private final ResumoAulaRepository resumoRepository;

    public AulaMapper(ResumoAulaRepository resumoRepository) {
        this.resumoRepository = resumoRepository;
    }

    public AulaDTO toDTO(Aula aula) {
        return new AulaDTO(
                aula.getId(),
                aula.getTurma().getId(),
                aula.getNumero(),
                aula.getTitulo(),
                aula.getData(),
                aula.getSituacao().name(),
                aula.getPrazoPosAula(),
                resumoRepository.findByAulaId(aula.getId())
                        .map(ResumoAula::getEmailEnviadoEm)
                        .orElse(null));
    }
}