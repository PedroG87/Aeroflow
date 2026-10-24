package br.com.aeroflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

@Entity
@Table(name = "avioes")
public class Aviao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Informe a matrícula.")
    @Size(max = 10, message = "A matrícula deve ter até 10 caracteres.")
    @Column(nullable = false, unique = true, length = 10)
    private String matricula;

    @NotBlank(message = "Informe o modelo.")
    @Size(max = 100, message = "O modelo deve ter até 100 caracteres.")
    @Column(nullable = false, length = 100)
    private String modelo;

    @NotBlank(message = "Informe o fabricante.")
    @Size(max = 100, message = "O fabricante deve ter até 100 caracteres.")
    @Column(nullable = false, length = 100)
    private String fabricante;

    @Min(value = 1, message = "A capacidade deve ser de pelo menos 1 passageiro.")
    @Column(nullable = false)
    private int capacidade;

    @Min(value = 1, message = "A autonomia deve ser maior que zero.")
    @Column(nullable = false)
    private int autonomia;

    @NotBlank(message = "Selecione o status operacional.")
    @Pattern(regexp = "Disponível|Em voo|Manutenção", message = "Selecione um status válido.")
    @Column(nullable = false, length = 20)
    private String status;

    @NotBlank(message = "Informe a próxima manutenção.")
    @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4}", message = "Use o formato DD/MM/AAAA.")
    @Column(name = "proxima_manutencao", nullable = false, length = 10)
    private String proximaManutencao;

    public Aviao() {
    }

    public Aviao(Long id, String matricula, String modelo, String fabricante, int capacidade,
                 int autonomia, String status, String proximaManutencao) {
        this.id = id;
        this.matricula = matricula;
        this.modelo = modelo;
        this.fabricante = fabricante;
        this.capacidade = capacidade;
        this.autonomia = autonomia;
        this.status = status;
        this.proximaManutencao = proximaManutencao;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula == null ? null : matricula.trim().toUpperCase(Locale.ROOT); }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo == null ? null : modelo.trim(); }
    public String getFabricante() { return fabricante; }
    public void setFabricante(String fabricante) { this.fabricante = fabricante == null ? null : fabricante.trim(); }
    public int getCapacidade() { return capacidade; }
    public void setCapacidade(int capacidade) { this.capacidade = capacidade; }
    public int getAutonomia() { return autonomia; }
    public void setAutonomia(int autonomia) { this.autonomia = autonomia; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getProximaManutencao() { return proximaManutencao; }
    public void setProximaManutencao(String proximaManutencao) { this.proximaManutencao = proximaManutencao; }
}
