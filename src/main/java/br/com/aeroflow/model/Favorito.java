package br.com.aeroflow.model;

import jakarta.persistence.*;

@Entity
@Table(name = "favoritos", uniqueConstraints = @UniqueConstraint(
        name = "uk_favorito_usuario_aviao", columnNames = {"usuario_id", "aviao_id"}))
public class Favorito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aviao_id", nullable = false)
    private Aviao aviao;

    protected Favorito() { }
    public Favorito(Usuario usuario, Aviao aviao) {
        this.usuario = usuario;
        this.aviao = aviao;
    }

    public Long getId() { return id; }
    public Aviao getAviao() { return aviao; }
}
