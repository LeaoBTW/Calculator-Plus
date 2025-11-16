package br.edu.calc.plus.controller;

import br.edu.calc.plus.domain.Partida;
import br.edu.calc.plus.domain.Usuario;
import br.edu.calc.plus.repo.JogoRepo;
import br.edu.calc.plus.repo.PartidaRepo;
import br.edu.calc.plus.repo.UsuarioRepo;
import br.edu.calc.plus.service.PartidaService;
import br.edu.calc.plus.util.LogadoUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Optional; // Add this import

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*; // Import all static methods from Mockito
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.calc.plus.service.JogoService;
import br.edu.calc.plus.domain.Jogo;
import br.edu.calc.plus.domain.EOperator;
import java.util.Arrays;
import static org.mockito.ArgumentMatchers.anyInt;

import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations; // Add this import

@SpringBootTest
@AutoConfigureMockMvc
public class PartidaConcurrencyTest {

    @Autowired
    private MockMvc mockMvc;

    @InjectMocks
    private PartidaService partidaService;

    private UsuarioRepo usuarioRepo = mock(UsuarioRepo.class);
    private PartidaRepo partidaRepo = mock(PartidaRepo.class);
    private JogoRepo jogoRepo = mock(JogoRepo.class);
    private LogadoUtil logadoUtil = mock(LogadoUtil.class);
    private JogoService jogoService = mock(JogoService.class);

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario testUser;
    private Partida testPartida;
    private final int NUM_CONCURRENT_REQUESTS = 50;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        testUser = new Usuario();
        testUser.setNome("Test User");
        testUser.setEmail("test@example.com");
        testUser.setSenha(passwordEncoder.encode("password"));
        testUser.setLogin("testuser");
        testUser.setCidade("TestCity");
        testUser.setDataNascimento(java.time.LocalDate.of(1990, 1, 1));
        when(usuarioRepo.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario userToSave = invocation.getArgument(0);
            userToSave.setId(1);
            return userToSave;
        });
        testUser = usuarioRepo.save(testUser);

        when(logadoUtil.getIdUserLogado(org.mockito.ArgumentMatchers.any(Authentication.class)))
                .thenReturn(testUser.getId());

        when(partidaRepo.save(any(Partida.class))).thenAnswer(invocation -> {
            Partida partidaToSave = invocation.getArgument(0);
            if (partidaToSave.getId() == null) {
                partidaToSave.setId(1); // Assign a dummy ID
            }
            return partidaToSave;
        });
        when(partidaRepo.getById(any(Integer.class))).thenReturn(testPartida);

        Jogo mockJogo = new Jogo(1, 10.0, 5.0, EOperator.soma, 15.0, 0.0, 10.0);
        when(jogoService.criarJogosAleatorio(anyInt(), anyInt())).thenReturn(Arrays.asList(mockJogo));

        when(jogoRepo.save(any(Jogo.class))).thenAnswer(invocation -> {
            Jogo jogoToSave = invocation.getArgument(0);
            if (jogoToSave.getIdjogo() == null) {
                jogoToSave.setIdjogo(1);
            }
            return jogoToSave;
        });

        testPartida = partidaService.iniciarPartida(testUser.getId());
        when(partidaRepo.findByIdAndUsuarioId(any(Integer.class), any(Integer.class))).thenReturn(testPartida);
        assertNotNull(testPartida);
        assertFalse(testPartida.getJogoList().isEmpty());
    }

    @Test
    void testConcurrentScoreUpdate() throws Exception {
        ExecutorService executorService = Executors.newFixedThreadPool(10);

        int idPartida = testPartida.getId();
        br.edu.calc.plus.domain.Jogo targetJogo = testPartida.getJogoList().get(0);
        int idJogo = targetJogo.getIdjogo();
        double jogoResultado = targetJogo.getResultado();
        double jogoBonus = targetJogo.getBonus();
        int pergunta = 1;

        double expectedBonificacao = 0.0;

        for (int i = 0; i < NUM_CONCURRENT_REQUESTS; i++) {
            final int requestNum = i;
            double cpResposta = (requestNum % 2 == 0) ? jogoResultado : jogoResultado + 1.0;

            if (cpResposta == jogoResultado) {
                expectedBonificacao += jogoBonus;
            } else {
                expectedBonificacao -= (jogoBonus / 2);
            }

            executorService.submit(() -> {
                try {
                    mockMvc.perform(post("/competicao/next")
                                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                                    .param("cpResposta", String.valueOf(cpResposta))
                                    .param("idp", String.valueOf(idPartida))
                                    .param("idjogo", String.valueOf(idJogo))
                                    .param("pergunta", String.valueOf(pergunta))
                                    .sessionAttr("tempoInicio", LocalDateTime.now()))
                            .andExpect(status().isOk());
                } catch (Exception e) {
                    fail("Concurrent request failed: " + e.getMessage());
                }
            });
        }

        executorService.shutdown();
        assertTrue(executorService.awaitTermination(60, TimeUnit.SECONDS), "Executor service did not terminate in time");

        Partida finalPartida = partidaService.getPartida(idPartida, testUser.getId());

        assertNotNull(finalPartida);
        assertNotEquals(expectedBonificacao, finalPartida.getBonificacao(), 0.001, "Race condition might be resolved, expected bonificacao to be incorrect.");
        assertEquals(0.0, finalPartida.getBonificacao(), 0.001, "Expected bonificacao to be 0.0 due to race condition.");
    }
}