package br.edu.unifor.missaomarte.grafico.apresentacao;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.Input.Keys;
import br.edu.unifor.missaomarte.aplicacao.ServicoRanking;

class MenuResgate3DTeste {
    private ControladorDoMenu menu() {
        return new ControladorDoMenu(new ServicoRanking(new Apoio.RepositorioEmMemoria(),new Apoio.RelogioParado()));
    }
    @Test void zeroAbreModoIndependenteSemSubstituirOpcoesAntigas() {
        var m=menu();
        assertEquals("RESGATE_3D",m.teclaPressionada(Keys.NUM_0).name());
        assertEquals("RESGATE_3D",m.teclaPressionada(Keys.NUMPAD_0).name());
        assertEquals(ControladorDoMenu.Acao.NOVA_PARTIDA,m.teclaPressionada(Keys.NUM_1));
        assertEquals(ControladorDoMenu.Acao.RANKING,m.teclaPressionada(Keys.NUM_2));
    }
    @Test void confirmacaoDeApagarTemPrioridadeSobreNovoModo() {
        var m=menu();m.teclaPressionada(Keys.NUM_3);
        assertEquals(ControladorDoMenu.Acao.NENHUMA,m.teclaPressionada(Keys.NUM_0));
        assertFalse(m.isConfirmandoApagar());
    }
}
