package br.edu.utfpr.participa.moderacao;

import br.edu.utfpr.participa.turma.Turma;
import br.edu.utfpr.participa.usuario.Usuario;
import jakarta.persistence.*;

@Entity
@Table(name = "turma_monitor", uniqueConstraints = @UniqueConstraint(columnNames = {"turma_id", "monitor_id"}))
public class TurmaMonitor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "turma_id", nullable = false)
    private Turma turma;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "monitor_id", nullable = false)
    private Usuario monitor;

    protected TurmaMonitor() { }
    public TurmaMonitor(Turma turma, Usuario monitor) { this.turma = turma; this.monitor = monitor; }
    public Long getId() { return id; }
    public Turma getTurma() { return turma; }
    public Usuario getMonitor() { return monitor; }
}
