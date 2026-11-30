package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.CategoriaDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Categoria não encontrada."));
    }

    @Transactional
    public Categoria salvar(CategoriaDTO dto) {
        String nomeNormalizado = dto.getNome().trim();

        Categoria categoria;
        if (dto.getId() == null) {
            if (categoriaRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
                throw new RegraNegocioException("Já existe uma categoria com este nome.");
            }
            categoria = new Categoria(nomeNormalizado);
        } else {
            categoria = buscarPorId(dto.getId());
            if (!categoria.getNome().equalsIgnoreCase(nomeNormalizado)
                    && categoriaRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
                throw new RegraNegocioException("Já existe uma categoria com este nome.");
            }
            categoria.setNome(nomeNormalizado);
        }

        return categoriaRepository.save(categoria);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarPorId(id);
        if (!categoria.getEventos().isEmpty()) {
            throw new RegraNegocioException("Não é possível excluir uma categoria vinculada a eventos.");
        }
        categoriaRepository.delete(categoria);
    }
}
