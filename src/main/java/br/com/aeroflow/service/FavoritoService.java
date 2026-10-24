package br.com.aeroflow.service;

import br.com.aeroflow.model.Favorito;
import br.com.aeroflow.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class FavoritoService {
    private final FavoritoRepository favoritos;
    private final UsuarioRepository usuarios;
    private final AviaoRepository avioes;

    public FavoritoService(FavoritoRepository favoritos, UsuarioRepository usuarios, AviaoRepository avioes) {
        this.favoritos = favoritos;
        this.usuarios = usuarios;
        this.avioes = avioes;
    }

    public List<Favorito> listar(Long usuarioId) { return favoritos.findByUsuarioIdOrderByIdDesc(usuarioId); }
    public boolean contem(Long usuarioId, Long aviaoId) {
        return favoritos.existsByUsuarioIdAndAviaoId(usuarioId, aviaoId);
    }

    @Transactional
    public void adicionar(Long usuarioId, Long aviaoId) {
        // O bloqueio por usuário evita favoritos duplicados em cliques simultâneos.
        var usuario = usuarios.buscarParaAtualizar(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var aviao = avioes.findById(aviaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!contem(usuarioId, aviaoId)) favoritos.save(new Favorito(usuario, aviao));
    }

    @Transactional
    public void remover(Long usuarioId, Long aviaoId) {
        usuarios.buscarParaAtualizar(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        favoritos.findByUsuarioIdAndAviaoId(usuarioId, aviaoId).ifPresent(favoritos::delete);
    }
}
