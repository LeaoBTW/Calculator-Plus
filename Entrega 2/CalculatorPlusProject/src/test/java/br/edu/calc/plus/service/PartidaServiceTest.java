package br.edu.calc.plus.service;

import br.edu.calc.plus.domain.Partida;
import br.edu.calc.plus.domain.Usuario;
import br.edu.calc.plus.repo.JogoRepo;
import br.edu.calc.plus.repo.PartidaRepo;
import br.edu.calc.plus.repo.UsuarioRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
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
    void criaESalvaPartidaNaIncialização() throws Exception {
        when(uDao.getById(idUsuario)).thenReturn(usuario);

        Partida partida = pService.iniciarPartida(idUsuario);
        assertNotNull(partida);
        verify(pDao, times(2)).save(any(Partida.class));
        verify(jogoService, times(1)).criarJogosAleatorio(eq(10), eq(idUsuario));
    }
    @Test
    void throwExceptionQuandoErroOcorre(){
        when(uDao.getById(idUsuario)).thenReturn(usuario);
        doThrow(new RuntimeException("Erro DB")).when(pDao).save(any(Partida.class));

        Exception exception = assertThrows(Exception.class, () ->{
            pService.iniciarPartida(idUsuario);
        });

        assertEquals("Erro ao criar a partida :: Erro DB", exception.getMessage());
    }
    @Test
    void savePartida() {
    }

    @Test
    void finalizaPartida() {
    }
}