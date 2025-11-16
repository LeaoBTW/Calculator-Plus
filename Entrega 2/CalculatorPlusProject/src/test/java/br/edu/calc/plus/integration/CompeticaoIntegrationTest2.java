package br.edu.calc.plus.integration;

import br.edu.calc.plus.domain.Partida;
import br.edu.calc.plus.domain.Usuario;
import br.edu.calc.plus.repo.PartidaRepo;
import br.edu.calc.plus.repo.UsuarioRepo;
import br.edu.calc.plus.service.PartidaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class CompeticaoIntegrationTest2 {

    @Autowired
    private PartidaService partidaService;

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private PartidaRepo partidaRepo;

//    @Test
//    @Transactional
//    public void testFluxoDePartida() throws Exception {
//        Usuario usuario = new Usuario(null, "testuser", "testuser", "testuser@test.com", "password", "city", LocalDate.now().minusYears(20));
//        usuario = usuarioRepo.save(usuario);
//
//        Partida partida = partidaService.iniciarPartida(usuario.getId());
//        assertNotNull(partida);
//        assertNotNull(partida.getId());
//        assertEquals(10, partida.getJogoList().size());
//
//        LocalDateTime startTime = LocalDateTime.now();
//
//        double resposta1 = 0;
//        switch (partida.getJogoList().get(0).getOperador()) {
//            case mais: resposta1 = partida.getJogoList().get(0).getValor1() + partida.getJogoList().get(0).getValor2(); break;
//            case menos: resposta1 = partida.getJogoList().get(0).getValor1() - partida.getJogoList().get(0).getValor2(); break;
//            case vezes: resposta1 = partida.getJogoList().get(0).getValor1() * partida.getJogoList().get(0).getValor2(); break;
//            case dividir: resposta1 = partida.getJogoList().get(0).getValor1() / partida.getJogoList().get(0).getValor2(); break;
//        }
//        partida = partidaService.savePartida(partida.getId(), usuario.getId(), 1, partida.getJogoList().get(0).getIdjogo(), resposta1);
//
//        double resposta2 = 0;
//        switch (partida.getJogoList().get(1).getOperador()) {
//            case mais: resposta2 = partida.getJogoList().get(1).getValor1() + partida.getJogoList().get(1).getValor2(); break;
//            case menos: resposta2 = partida.getJogoList().get(1).getValor1() - partida.getJogoList().get(1).getValor2(); break;
//            case vezes: resposta2 = partida.getJogoList().get(1).getValor1() * partida.getJogoList().get(1).getValor2(); break;
//            case dividir: resposta2 = partida.getJogoList().get(1).getValor1() / partida.getJogoList().get(1).getValor2(); break;
//        }
//        partida = partidaService.savePartida(partida.getId(), usuario.getId(), 2, partida.getJogoList().get(1).getIdjogo(), resposta2);
//
//        Thread.sleep(1000);
//        partida = partidaService.FinalizaPartida(partida.getId(), usuario.getId(), startTime);
//
//        Partida partidaFinalizada = partidaRepo.findById(partida.getId()).orElse(null);
//        assertNotNull(partidaFinalizada);
//        assertTrue(partidaFinalizada.getTempo() > 0);
//        assertEquals(2, partidaFinalizada.getAcertos());
//    }
}