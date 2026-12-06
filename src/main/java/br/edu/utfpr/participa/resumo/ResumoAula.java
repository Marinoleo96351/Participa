package br.edu.utfpr.participa.resumo;

import br.edu.utfpr.participa.aula.Aula;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "resumo_aula")
public class ResumoAula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "aula_id", nullable = false, unique = true)
    private Aula aula;

    @Column(name = "gerado_em", nullable = false)
    private Instant geradoEm;

    @Column(name = "email_enviado_em")
    private Instant emailEnviadoEm;

    protected ResumoAula() {
    }

    public ResumoAula(Aula aula) {
        this.aula = aula;
        this.geradoEm = Instant.now();
    }

    public void marcarEmailEnviado(Instant quando) {
        this.emailEnviadoEm = quando;
    }

    public Long getId() {
        return id;
    }

    public Aula getAula() {
        return aula;
    }

    public Instant getGeradoEm() {
        return geradoEm;
    }

    public Instant getEmailEnviadoEm() {
        return emailEnviadoEm;
    }
}