package br.com.aeroflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "voos")
public class Voo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String origem;

    @Column(nullable = false, length = 100)
    private String destino;

    @Column(nullable = false, length = 5)
    private String horario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aviao_id", nullable = false)
    private Aviao aviao;

    @Column(nullable = false, length = 30)
    private String status;

    protected Voo() {
    }

    public Voo(String codigo, String origem, String destino, String horario, Aviao aviao, String status) {
        this.codigo = codigo;
        this.origem = origem;
        this.destino = destino;
        this.horario = horario;
        this.aviao = aviao;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getOrigem() { return origem; }
    public String getDestino() { return destino; }
    public String getHorario() { return horario; }
    public Aviao getAviao() { return aviao; }
    public String getAeronave() { return aviao.getMatricula(); }
    public String getStatus() { return status; }
}
