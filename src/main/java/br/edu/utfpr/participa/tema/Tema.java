package br.edu.utfpr.participa.tema;

import br.edu.utfpr.participa.aula.Aula;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tema")
public class Tema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "aula_id", nullable = false)
    private Aula aula;

    @Column(nullable = false, length = 60)
    private String nome;

    protected Tema() {
    }

    public Tema(Aula aula, String nome) {
        this.aula = aula;
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public Aula getAula() {
        return aula;
    }

    public String getNome() {
        return nome;
    }
}