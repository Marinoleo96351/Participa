package br.edu.utfpr.participa.moderacao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "termo_ofensivo")
public class TermoOfensivo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 80)
    private String termo;

    protected TermoOfensivo() { }
    public TermoOfensivo(String termo) { this.termo = termo; }
    public Long getId() { return id; }
    public String getTermo() { return termo; }
}
