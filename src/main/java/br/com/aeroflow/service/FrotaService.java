package br.com.aeroflow.service;

import br.com.aeroflow.model.Aviao;
import br.com.aeroflow.model.Voo;
import br.com.aeroflow.exception.RegraDeNegocioException;
import br.com.aeroflow.repository.FavoritoRepository;
import br.com.aeroflow.repository.AviaoRepository;
import br.com.aeroflow.repository.VooRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class FrotaService {
    private final AviaoRepository aviaoRepository;
    private final VooRepository vooRepository;
    private final FavoritoRepository favoritoRepository;

    public FrotaService(AviaoRepository aviaoRepository, VooRepository vooRepository,
                        FavoritoRepository favoritoRepository) {
        this.aviaoRepository = aviaoRepository;
        this.vooRepository = vooRepository;
        this.favoritoRepository = favoritoRepository;
    }

    public List<Aviao> listar() {
        return aviaoRepository.findAllByOrderByIdAsc();
    }

    public Optional<Aviao> buscarPorId(Long id) {
        return aviaoRepository.findById(id);
    }

    @Transactional
    public void cadastrar(Aviao aviao) {
        if (matriculaExiste(aviao.getMatricula())) {
            throw new RegraDeNegocioException("Já existe uma aeronave com esta matrícula.");
        }
        // O identificador de um cadastro novo sempre é gerado pelo banco.
        aviao.setId(null);
        aviaoRepository.saveAndFlush(aviao);
    }

    @Transactional
    public void atualizarStatus(Long id, String status) {
        if (!List.of("Disponível", "Em voo", "Manutenção").contains(status)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Status inválido.");
        }
        var aviao = aviaoRepository.findById(id).orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        aviao.setStatus(status);
    }

    public boolean matriculaExiste(String matricula) {
        return aviaoRepository.existsByMatriculaIgnoreCase(matricula);
    }

    public long contarPorStatus(String status) {
        return aviaoRepository.countByStatus(status);
    }

    public List<Voo> listarVoos() {
        return vooRepository.findAllByOrderByHorarioAsc();
    }

    @Transactional
    @PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
    public void editar(Long id, Aviao dados) {
        var aviao = buscarParaEscrita(id);
        if (aviaoRepository.existsByMatriculaIgnoreCaseAndIdNot(dados.getMatricula(), id)) {
            throw new RegraDeNegocioException("Já existe uma aeronave com esta matrícula.");
        }
        // Atualiza o registro do caminho; o ID do formulario nunca escolhe o alvo.
        aviao.setMatricula(dados.getMatricula());
        aviao.setModelo(dados.getModelo());
        aviao.setFabricante(dados.getFabricante());
        aviao.setCapacidade(dados.getCapacidade());
        aviao.setAutonomia(dados.getAutonomia());
        aviao.setStatus(dados.getStatus());
        aviao.setProximaManutencao(dados.getProximaManutencao());
        aviaoRepository.flush();
    }

    @PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
    public String impedimentoExclusao(Long id) {
        if (vooRepository.existsByAviaoId(id)) {
            return "Não é possível excluir esta aeronave: existem voos vinculados.";
        }
        if (favoritoRepository.existsByAviaoId(id)) {
            return "Não é possível excluir esta aeronave: existem favoritos vinculados. Remova os favoritos antes de excluir.";
        }
        return null;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
    public void excluir(Long id) {
        var aviao = buscarParaEscrita(id);
        String impedimento = impedimentoExclusao(id);
        if (impedimento != null) throw new RegraDeNegocioException(impedimento);
        aviaoRepository.delete(aviao);
        // A FK continua protegendo a exclusao em caso de vinculos concorrentes.
        aviaoRepository.flush();
    }

    private Aviao buscarParaEscrita(Long id) {
        return aviaoRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aeronave não encontrada"));
    }
}
