package br.edu.utfpr.participa.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "aceite_termo_em")
    private Instant aceiteTermoEm;

    @Column(name = "orientacao_vista_em")
    private Instant orientacaoVistaEm;

    protected Usuario() {
    }

    public Usuario(String nome, String email, String senhaHash, Perfil perfil) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
        this.criadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAceiteTermoEm() {
        return aceiteTermoEm;
    }

    public Instant getOrientacaoVistaEm() {
        return orientacaoVistaEm;
    }

    public boolean isAceiteTermo() {
        return aceiteTermoEm != null;
    }

    public boolean isOrientacaoVista() {
        return orientacaoVistaEm != null;
    }

    public void registrarAceiteTermo(Instant instante) {
        if (aceiteTermoEm == null) aceiteTermoEm = instante;
    }

    public void registrarOrientacaoVista(Instant instante) {
        if (orientacaoVistaEm == null) orientacaoVistaEm = instante;
    }

    public void promoverAMonitor() {
        if (perfil == Perfil.ESTUDANTE) {
            perfil = Perfil.MONITOR;
        }
    }
}
