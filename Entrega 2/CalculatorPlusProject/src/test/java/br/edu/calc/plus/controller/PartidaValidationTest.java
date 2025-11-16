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
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf; // Import csrf

import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.calc.plus.service.JogoService;
import br.edu.calc.plus.domain.Jogo;
import br.edu.calc.plus.domain.EOperator;
import java.util.Arrays;
import static org.mockito.ArgumentMatchers.anyInt;

@SpringBootTest
@AutoConfigureMockMvc
public class PartidaValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartidaService partidaService;

    @MockBean
    private UsuarioRepo usuarioRepo;
    @MockBean
    private PartidaRepo partidaRepo;
    @MockBean
    private JogoRepo jogoRepo;
    @MockBean
    private LogadoUtil logadoUtil;
    @MockBean
    private JogoService jogoService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario testUser;
    private Partida testPartida;

    @BeforeEach
    void setUp() throws Exception {

        testUser = new Usuario();
        testUser.setNome("Test User");
        testUser.setEmail("test@example.com");
        testUser.setSenha(passwordEncoder.encode("password"));
        testUser.setLogin("testuser");
        testUser.setCidade("TestCity");
        testUser.setDataNascimento(LocalDate.of(1990, 1, 1));

        when(usuarioRepo.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario userToSave = invocation.getArgument(0);
            userToSave.setId(1);
            return userToSave;
        });
        testUser = usuarioRepo.save(testUser);

        when(usuarioRepo.findByLogin(testUser.getLogin())).thenReturn(Optional.of(testUser));

        when(logadoUtil.getIdUserLogado(org.mockito.ArgumentMatchers.any(Authentication.class)))
                .thenReturn(testUser.getId());

        testPartida = new Partida();
        testPartida.setId(1);
        testPartida.setUsuario(testUser);
        testPartida.setData(LocalDateTime.now());
        testPartida.setBonificacao(10.0);
        testPartida.setTempo(1);

        Jogo mockJogo = new Jogo(1, 10.0, 5.0, EOperator.soma, 15.0, 0.0, 10.0); // Set ID to 1
        when(jogoService.criarJogosAleatorio(anyInt(), anyInt())).thenReturn(Arrays.asList(mockJogo));
        testPartida.setJogoList(Arrays.asList(mockJogo));

        when(partidaService.iniciarPartida(testUser.getId())).thenReturn(testPartida);

        when(partidaRepo.save(any(Partida.class))).thenAnswer(invocation -> {
            Partida partidaToSave = invocation.getArgument(0);
            if (partidaToSave.getId() == null) {
                partidaToSave.setId(1); // Assign a dummy ID
            }
            return partidaToSave;
        });

        when(jogoRepo.save(any(Jogo.class))).thenAnswer(invocation -> {
            Jogo jogoToSave = invocation.getArgument(0);
            if (jogoToSave.getIdjogo() == null) {
                jogoToSave.setIdjogo(1); // Assign a dummy ID
            }
            return jogoToSave;
        });

        doThrow(new Exception("partida não encontrada ")).when(partidaService).savePartida(eq(99999), any(Integer.class), anyInt(), anyInt(), anyDouble());
    }

    @Test
    void testInvalidCpRespostaNonNumeric() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "abc")
                        .param("idp", String.valueOf(testPartida.getId()))
                        .param("idjogo", String.valueOf(testPartida.getJogoList().get(0).getIdjogo()))
                        .param("perg", "1")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, For input string: \"abc\""));
    }

    @Test
    void testInvalidIdpNonNumeric() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "10.0")
                        .param("idp", "xyz")
                        .param("idjogo", String.valueOf(testPartida.getJogoList().get(0).getIdjogo()))
                        .param("perg", "1")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, For input string: \"xyz\""));
    }

    @Test
    void testInvalidIdJogoNonNumeric() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "10.0")
                        .param("idp", String.valueOf(testPartida.getId()))
                        .param("idjogo", "def")
                        .param("perg", "1")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, For input string: \"def\""));
    }

    @Test
    void testInvalidPerguntaNonNumeric() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "10.0")
                        .param("idp", String.valueOf(testPartida.getId()))
                        .param("idjogo", String.valueOf(testPartida.getJogoList().get(0).getIdjogo()))
                        .param("perg", "ghi")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, For input string: \"ghi\""));
    }

    @Test
    void testInvalidPerguntaOutOfRangeZero() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "10.0")
                        .param("idp", String.valueOf(testPartida.getId()))
                        .param("idjogo", String.valueOf(testPartida.getJogoList().get(0).getIdjogo()))
                        .param("perg", "0")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, Erro na passagem de parâmetro"));
    }

    @Test
    void testInvalidPerguntaOutOfRangeEleven() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "10.0")
                        .param("idp", String.valueOf(testPartida.getId()))
                        .param("idjogo", String.valueOf(testPartida.getJogoList().get(0).getIdjogo()))
                        .param("perg", "11")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, Erro na passagem de parâmetro"));
    }

    @Test
    void testNonExistentPartidaId() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(user(testUser.getLogin()).password(testUser.getSenha()).roles("CLIENTE")).with(csrf()) // Add .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("cpResposta", "10.0")
                        .param("idp", String.valueOf(99999))
                        .param("idjogo", String.valueOf(testPartida.getJogoList().get(0).getIdjogo()))
                        .param("perg", "1")
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, partida não encontrada "));
    }

    @Test
    void testJogoIndexOutOfBounds() throws Exception {
    }
}