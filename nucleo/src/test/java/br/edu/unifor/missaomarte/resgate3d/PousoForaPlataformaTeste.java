package br.edu.unifor.missaomarte.resgate3d;

import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class PousoForaPlataformaTeste {
    @Test
    void tocarSoloNaturalDestroiNaveEEncerraMissaoImediatamente() throws Exception {
        MissaoResgate3D missao = emQueda(40, 1.3, 0);
        missao.atualizar(0.2, Entrada.PARADA);
        assertDestruida(missao);
        assertEquals(1.1, missao.quadro().nave().y(), 1e-7);
        Quadro encerrado = missao.quadro();
        missao.atualizar(8, new Entrada(1, 1, 1, false));
        assertEquals(encerrado, missao.quadro());
    }

    @Test
    void tocarTopoDaRochaTambemDestroiSemQuicar() throws Exception {
        MissaoResgate3D missao = emQueda(36, 18.3, 44);
        missao.atualizar(0.2, Entrada.PARADA);
        assertDestruida(missao);
        assertEquals(18.1, missao.quadro().nave().y(), 1e-7);
    }

    @Test
    void quedaLentaSobrePlataformaValidaConfirmaPouso() {
        MissaoResgate3D missao = new MissaoResgate3D();
        missao.atualizar(0.5, new Entrada(0, 0, 1, false));
        missao.atualizar(8, Entrada.PARADA);
        assertTrue(missao.quadro().nave().pousada());
        assertEquals("base", missao.quadro().nave().plataformaId());
        assertEquals(Estado.EM_ANDAMENTO, missao.quadro().estado());
        assertEquals(100, missao.quadro().casco());
    }

    private static void assertDestruida(MissaoResgate3D missao) {
        Quadro q = missao.quadro();
        assertEquals(Estado.DERROTA, q.estado());
        assertEquals(0, q.casco());
        assertEquals(0, q.nave().vx());
        assertEquals(0, q.nave().vy());
        assertEquals(0, q.nave().vz());
        assertFalse(q.nave().pousada());
        assertNull(q.nave().plataformaId());
        assertTrue(q.mensagem().contains("fora da plataforma"));
    }

    private static MissaoResgate3D emQueda(double x, double y, double z) throws Exception {
        MissaoResgate3D missao = new MissaoResgate3D();
        campo(missao, "pousadaEm", null);
        campo(missao, "x", x);
        campo(missao, "y", y);
        campo(missao, "z", z);
        campo(missao, "vx", 0.3);
        campo(missao, "vy", -3.0);
        campo(missao, "vz", 0.3);
        return missao;
    }

    private static void campo(MissaoResgate3D missao, String nome, Object valor) throws Exception {
        Field campo = MissaoResgate3D.class.getDeclaredField(nome);
        campo.setAccessible(true);
        campo.set(missao, valor);
    }
}
