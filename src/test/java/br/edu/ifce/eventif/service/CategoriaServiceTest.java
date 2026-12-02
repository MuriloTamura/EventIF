package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.CategoriaDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void deveSalvarNovaCategoriaComSucesso() {
        CategoriaDTO dto = new CategoriaDTO(null, "  Tecnologia  ");

        when(categoriaRepository.existsByNomeIgnoreCase("Tecnologia")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        Categoria salva = categoriaService.salvar(dto);

        assertEquals("Tecnologia", salva.getNome());
        verify(categoriaRepository).save(any(Categoria.class));
    }

    @Test
    void deveLancarExcecaoQuandoNomeCategoriaDuplicado() {
        CategoriaDTO dto = new CategoriaDTO(null, "Tecnologia");

        when(categoriaRepository.existsByNomeIgnoreCase("Tecnologia")).thenReturn(true);

        assertThrows(RegraNegocioException.class, () -> categoriaService.salvar(dto));
    }

    @Test
    void deveExcluirCategoriaSemEventos() {
        Categoria categoria = new Categoria("Tecnologia");
        categoria.setId(1L);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));

        categoriaService.excluir(1L);

        verify(categoriaRepository).delete(categoria);
    }

    @Test
    void deveLancarExcecaoAoExcluirCategoriaVinculadaAEventos() {
        Categoria categoria = new Categoria("Tecnologia");
        categoria.setId(1L);
        categoria.getEventos().add(new Evento());

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));

        assertThrows(RegraNegocioException.class, () -> categoriaService.excluir(1L));
    }
}
