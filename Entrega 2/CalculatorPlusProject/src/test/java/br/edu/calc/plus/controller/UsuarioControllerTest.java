package br.edu.calc.plus.controller;

import br.edu.calc.plus.domain.dto.UserDTO;
import br.edu.calc.plus.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class UsuarioControllerTest {

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioController usuarioController;

    private MockMvc mockMvc;

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(usuarioController).build();
    }

    @DisplayName("Testa página de Cadastro ")
    @Test
    public void testCadastro() throws Exception {
        mockMvc.perform(get("/user"))
                .andExpect(status().isOk())
                .andExpect(view().name("cadastro"))
                .andExpect(model().attributeExists("usuario"));
    }

    @DisplayName("Testa salvar usuário com sucesso")
    @Test
    public void testSaveUser_Success() throws Exception {
        UserDTO userDTO = new UserDTO();
        userDTO.setNome("test");
        userDTO.setLogin("test");
        userDTO.setSenha("123456");
        userDTO.setEmail("test@test.com");
        userDTO.setCidade("test");
        userDTO.setNascimento(LocalDate.now().minusYears(20));

        when(passwordEncoder.encode(any())).thenReturn("encodedPassword");
        doNothing().when(usuarioService).save(any(UserDTO.class));

        mockMvc.perform(post("/user")
                        .flashAttr("usuario", userDTO))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"))
                .andExpect(flash().attributeExists("success"));
    }

    @DisplayName("Testa salva User com erro de validação Validation Error")
    @Test
    public void testSaveUser_ValidationError() throws Exception {
        UserDTO userDTO = new UserDTO();

        mockMvc.perform(post("/user")
                        .flashAttr("usuario", userDTO))
                .andExpect(status().isOk())
                .andExpect(view().name("cadastro"))
                .andExpect(model().hasErrors());
    }
}
