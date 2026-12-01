package br.edu.utfpr.participa.privacidade;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "participacao_agregada")
public class ParticipacaoAgregada {

    @Id
    @Column(name = "turma_id")
    private Long turmaId;

    @Column(name = "total_duvidas", nullable = false)
    private int totalDuvidas;

    @Column(name = "total_apoios", nullable = false)
    private int totalApoios;

    @Column(name = "total_respostas", nullable = false)
    private int totalRespostas;

    @Column(name = "gravada_em", nullable = false)
    private Instant gravadaEm;

    protected ParticipacaoAgregada() {
    }

    public ParticipacaoAgregada(Long turmaId, long totalDuvidas, long totalApoios, long totalRespostas, Instant gravadaEm) {
        this.turmaId = turmaId;
        atualizar(totalDuvidas, totalApoios, totalRespostas, gravadaEm);
    }

    public void atualizar(long totalDuvidas, long totalApoios, long totalRespostas, Instant gravadaEm) {
        this.totalDuvidas = Math.toIntExact(totalDuvidas);
        this.totalApoios = Math.toIntExact(totalApoios);
        this.totalRespostas = Math.toIntExact(totalRespostas);
        this.gravadaEm = gravadaEm;
    }

    public Long getTurmaId() {
        return turmaId;
    }

    public int getTotalDuvidas() {
        return totalDuvidas;
    }

    public int getTotalApoios() {
        return totalApoios;
    }

    public int getTotalRespostas() {
        return totalRespostas;
    }

    public Instant getGravadaEm() {
        return gravadaEm;
    }
}
