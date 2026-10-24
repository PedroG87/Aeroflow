package br.com.aeroflow.service;

import br.com.aeroflow.model.Aviao;
import br.com.aeroflow.model.Voo;
import br.com.aeroflow.repository.AviaoRepository;
import br.com.aeroflow.repository.VooRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class FrotaService {
    private final AviaoRepository aviaoRepository;
    private final VooRepository vooRepository;

    public FrotaService(AviaoRepository aviaoRepository, VooRepository vooRepository) {
        this.aviaoRepository = aviaoRepository;
        this.vooRepository = vooRepository;
    }

    public List<Aviao> listar() {
        return aviaoRepository.findAllByOrderByIdAsc();
    }

    public Optional<Aviao> buscarPorId(Long id) {
        return aviaoRepository.findById(id);
    }

    @Transactional
    public void cadastrar(Aviao aviao) {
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
}
