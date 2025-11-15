package br.edu.calc.plus.service;

import br.edu.calc.plus.domain.Partida;
import br.edu.calc.plus.domain.Usuario;
import br.edu.calc.plus.domain.dto.JogoListDTO;
import br.edu.calc.plus.repo.JogoRepo;
import br.edu.calc.plus.repo.PartidaRepo;
import br.edu.calc.plus.repo.UsuarioRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PartidaServiceTest {

    @Mock
    private PartidaRepo pDao;

    @Mock
    private JogoRepo jDao;

    @Mock
    private UsuarioRepo uDao;

    @Mock
    private JogoService jogoService;

    @InjectMocks
    private PartidaService pService;

    private Usuario usuario;
    private final Integer idUsuario = 100;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(idUsuario);
        usuario.setNome("Tester");
    }

    @Test
    @DisplayName("Testa a criação de uma Partida e 10 jogos aleátorios na inicialização.")
    void criaESalvaPartidaNaIncialização() throws Exception {
        when(uDao.getById(idUsuario)).thenReturn(usuario);

        Partida partida = pService.iniciarPartida(idUsuario);
        assertNotNull(partida);
        verify(pDao, times(2)).save(any(Partida.class));
        verify(jogoService, times(1)).criarJogosAleatorio(eq(10), eq(idUsuario));
    }

    @Test
    @DisplayName("Testa a falha, o lançamento de exceção quando o salvamento no banco falhar.")
    void throwExceptionQuandoErroOcorre() {
        when(uDao.getById(idUsuario)).thenReturn(usuario);
        doThrow(new RuntimeException("Erro DB")).when(pDao).save(any(Partida.class));

        Exception exception = assertThrows(Exception.class, () -> {
            pService.iniciarPartida(idUsuario);
        });

        assertEquals("Erro ao criar a partida :: Erro DB", exception.getMessage());
    }

    @Test
    @DisplayName("Testa retorno de lista vazia caso não tenha partidas")
    void getMeusJogos_ListaVazia() {
        List<Partida> listaVazia = new ArrayList<>();
        when(pDao.findByUsuarioId(anyInt())).thenReturn(listaVazia);

        List<JogoListDTO> resultado = pService.getMeusJogos(123);
        assertNotNull(resultado, "A lista de DTOs não deve ser nula.");
        assertTrue(resultado.isEmpty(), "A lista de DTOs deve estar vazia.");

        verify(pDao, times(1)).findByUsuarioId(eq(123));
    }

    @Test
    @DisplayName("Testa mapeamento de dados do JogosDTO")
    void getMeusJogos_MapeamentoDTO(){
        LocalDateTime dataPartida = LocalDateTime.of(2025, 11, 14, 10, 0, 0);

        Partida partida1 = mock(Partida.class);
        when(partida1.getId()).thenReturn(1);
        when(partida1.getData()).thenReturn(dataPartida);
        when(partida1.getBonificacao()).thenReturn(50.0);
        when(partida1.getAcertos()).thenReturn(5);
        when(partida1.getErros()).thenReturn(2);
        when(partida1.getTempo()).thenReturn(120L);

        Partida partida2 = mock(Partida.class);
        when(partida2.getId()).thenReturn(2);
        when(partida2.getData()).thenReturn(dataPartida.plusDays(1));
        when(partida2.getBonificacao()).thenReturn(100.0);
        when(partida2.getAcertos()).thenReturn(10);
        when(partida2.getErros()).thenReturn(0);
        when(partida2.getTempo()).thenReturn(90L);

        List<Partida> partidas = List.of(partida1, partida2);
        int idUser = 456;
        when(pDao.findByUsuarioId((eq(idUser)))).thenReturn(partidas);

        List<JogoListDTO> resultado = pService.getMeusJogos(idUser);

        assertEquals(2, resultado.size(), "A lista deve conter 2 DTOs.");

        JogoListDTO dto1 = resultado.get(0);
        assertEquals(1, dto1.getIdPartida(), "O ID da Partida 1 deve ser mapeado corretamente.");
        assertEquals(dataPartida, dto1.getDataJogo(), "A data da Partida 1 deve ser mapeada corretamente.");
        assertEquals(50.0, dto1.getBonificacao(), 0.001, "A bonificação da Partida 1 deve ser mapeada.");
        assertEquals(5, dto1.getAcertos(), "Os acertos da Partida 1 devem ser mapeados.");
        assertEquals(2, dto1.getErros(), "Os erros da Partida 1 devem ser mapeados.");
        assertEquals(120L, dto1.getTempo(), "O tempo da Partida 1 deve ser mapeado.");

        JogoListDTO dto2 = resultado.get(1);
        assertEquals(2, dto2.getIdPartida(), "O ID da Partida 2 deve ser mapeado corretamente.");
        assertEquals(100.0, dto2.getBonificacao(), 0.001, "A bonificação da Partida 2 deve ser mapeada.");

        verify(pDao, times(1)).findByUsuarioId(eq(idUser));
    }
}