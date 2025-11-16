package br.edu.calc.plus.controller;

import br.edu.calc.plus.config.security.user.UserLogado;
import br.edu.calc.plus.domain.Jogo;
import br.edu.calc.plus.domain.Partida;
import br.edu.calc.plus.domain.Usuario;
import br.edu.calc.plus.domain.dto.JogoListDTO;
import br.edu.calc.plus.domain.EOperator;
import br.edu.calc.plus.service.JogoService;
import br.edu.calc.plus.service.PartidaService;
import br.edu.calc.plus.util.LogadoUtil;
import br.edu.calc.plus.repo.UsuarioRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CompeticaoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private JogoService jogoService;

    @Mock
    private PartidaService partidaService;

    @Mock
    private LogadoUtil logadoUtil;

    @InjectMocks
    private CompeticaoController competicaoController;

    private Partida partida;
    private UserLogado userLogado;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(competicaoController).build();
        // Adjusted to use current domain constructors
        usuario = new Usuario(1, "Test User", "testuser", "test@user.com", "password", "Cidade", java.time.LocalDate.now());
        partida = new Partida(1, LocalDateTime.now(), 10.0, 1L);
        partida.setUsuario(usuario);
        partida.setJogoList(List.of(new Jogo(1, 1.0, 2.0, EOperator.soma, 3.0, 0.0, 0.0)));

        when(logadoUtil.getIdUserLogado(any())).thenReturn(usuario.getId());
    }

    @DisplayName("Teste de Meus Jogos")
    @Test
    void testMeusJogos() throws Exception {
    // PartidaService.getMeusJogos returns a list of JogoListDTO
    JogoListDTO dto = new JogoListDTO(partida.getId(), partida.getData(), partida.getBonificacao(), partida.getAcertos(), partida.getErros(), partida.getTempo());
    when(partidaService.getMeusJogos(usuario.getId())).thenReturn(Collections.singletonList(dto));

    mockMvc.perform(get("/competicao"))
        .andExpect(status().isOk())
        .andExpect(view().name("minhasCompeticoes"))
        .andExpect(model().attributeExists("lista"))
        .andExpect(model().attribute("lista", Collections.singletonList(dto)));
    }

    @DisplayName("Teste de Detalhe Partida busca o Successa")
    @Test
    void testDetalhePartida_Success() throws Exception {
        when(partidaService.getPartida(partida.getId(), usuario.getId())).thenReturn(partida);

        mockMvc.perform(get("/competicao/{id}/detalhe", partida.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("detalheJogo"))
                .andExpect(model().attributeExists("partida"))
                .andExpect(model().attribute("partida", partida));
    }

    @DisplayName("Testando Detalhe Partida com retorno Not Found")
    @Test
    void testDetalhePartida_NotFound() throws Exception {
        int partidaId = 999;
        String errorMessage = "Partida não encontrada";
        when(partidaService.getPartida(partidaId, usuario.getId())).thenThrow(new RuntimeException(errorMessage));

        mockMvc.perform(get("/competicao/{id}/detalhe", partidaId))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attribute("error", errorMessage));
    }

    @DisplayName("Testa a criação de um  Novo Jogo")
    @Test
    void testNovoJogo_Success() throws Exception {
        when(partidaService.userJaCompetiuHoje(usuario.getId())).thenReturn(false);
        when(partidaService.iniciarPartida(usuario.getId())).thenReturn(partida);

        mockMvc.perform(get("/competicao/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("jogar"))
                .andExpect(model().attribute("idPartida", partida.getId()))
                .andExpect(model().attribute("jogo", partida.getJogoList().get(0)))
                .andExpect(model().attribute("pergunta", 1))
                .andExpect(request().sessionAttribute("tempoInicio", org.hamcrest.Matchers.notNullValue()));
    }

    @DisplayName("Testa criar um Novo Jogo que já foi jogado")
    @Test
    void testNovoJogo_AlreadyPlayed() throws Exception {
        when(partidaService.userJaCompetiuHoje(usuario.getId())).thenReturn(true);

        mockMvc.perform(get("/competicao/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attribute("success", "Já Participou da competição hoje!!! Aguarde até amanhã"));
    }

    @DisplayName("Testa um Novo Jogo com Error na inicialização")
    @Test
    void testNovoJogo_ErrorOnStart() throws Exception {
        String errorMessage = "Erro ao iniciar";
        when(partidaService.userJaCompetiuHoje(usuario.getId())).thenReturn(false);
        when(partidaService.iniciarPartida(usuario.getId())).thenThrow(new RuntimeException(errorMessage));

        mockMvc.perform(get("/competicao/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attribute("error", "Erro ao iniciar partida, " + errorMessage));
    }

    @DisplayName("Testa Next Jogo com retorno Continue")
    @Test
    void testNextJogo_Continue() throws Exception {
        int currentQuestion = 5;
    partida.setJogoList(Collections.nCopies(10, new Jogo(1, 1.0, 2.0, EOperator.soma, 3.0, 0.0, 0.0)));
        when(partidaService.savePartida(anyInt(), anyInt(), anyInt(), anyInt(), anyDouble())).thenReturn(partida);

        mockMvc.perform(post("/competicao/next")
                        .with(csrf())
                        .param("cpResposta", "3.0")
                        .param("idp", String.valueOf(partida.getId()))
                        .param("idjogo", "1")
                        .param("perg", String.valueOf(currentQuestion)))
                .andExpect(status().isOk())
                .andExpect(view().name("jogar"))
                .andExpect(model().attribute("idPartida", partida.getId()))
                .andExpect(model().attribute("pergunta", currentQuestion + 1));
    }

    @DisplayName("Testa Next Jogo com retorno Finish")
    @Test
    void testNextJogo_Finish() throws Exception {
        int currentQuestion = 10;
    partida.setJogoList(Collections.nCopies(10, new Jogo(1, 1.0, 2.0, EOperator.soma, 3.0, 0.0, 0.0)));
        when(partidaService.savePartida(anyInt(), anyInt(), anyInt(), anyInt(), anyDouble())).thenReturn(partida);
        when(partidaService.FinalizaPartida(anyInt(), anyInt(), any(LocalDateTime.class))).thenReturn(partida);

        mockMvc.perform(post("/competicao/next")
                        .with(csrf())
                        .param("cpResposta", "3.0")
                        .param("idp", String.valueOf(partida.getId()))
                        .param("idjogo", "1")
                        .param("perg", String.valueOf(currentQuestion))
                        .sessionAttr("tempoInicio", LocalDateTime.now()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao/" + partida.getId() + "/detalhe"))
                .andExpect(flash().attribute("success", "Fim da participação por hoje, Até amanhã"));
    }

    @DisplayName("Testa Next Jogo esperando retorno Invalid Question Number")
    @Test
    void testNextJogo_InvalidQuestionNumber() throws Exception {
        mockMvc.perform(post("/competicao/next")
                        .with(csrf())
                        .param("cpResposta", "3.0")
                        .param("idp", "1")
                        .param("idjogo", "1")
                        .param("perg", "11")) // Invalid question number
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attributeExists("error"));
    }

    @DisplayName("Testa Next Jogo Service esperando Error")
    @Test
    void testNextJogo_ServiceError() throws Exception {
        String errorMessage = "Erro ao salvar";
        when(partidaService.savePartida(anyInt(), anyInt(), anyInt(), anyInt(), anyDouble()))
                .thenThrow(new RuntimeException(errorMessage));

        mockMvc.perform(post("/competicao/next")
                        .with(csrf())
                        .param("cpResposta", "3.0")
                        .param("idp", "1")
                        .param("idjogo", "1")
                        .param("perg", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/competicao"))
                .andExpect(flash().attribute("error", "Erro ao salvar a resposta, " + errorMessage));
    }
}
