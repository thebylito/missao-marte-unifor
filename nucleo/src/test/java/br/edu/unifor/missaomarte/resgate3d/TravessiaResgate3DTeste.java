package br.edu.unifor.missaomarte.resgate3d;

import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class TravessiaResgate3DTeste {
    private final MissaoResgate3D missao = new MissaoResgate3D();

    @Test
    void atravessaPorBaixoSemDano() throws Exception {
        posicionar(missao, 0, 8, 36, 0, 0, 18);
        missao.atualizar(0.9, new Entrada(1, 0, 0, false));
        assertTrue(missao.quadro().nave().z() > 48.3);
        assertEquals(100, missao.quadro().casco());
        assertFalse(missao.quadro().nave().pousada());
    }

    @Test
    void atravessaAcimaDoArcoSemDano() throws Exception {
        posicionar(missao, 0, 22, 36, 0, 0, 18);
        missao.atualizar(0.9, new Entrada(1, 0, 0, false));
        assertTrue(missao.quadro().nave().z() > 48.3);
        assertEquals(100, missao.quadro().casco());
    }

    @Test
    void frenteDoTetoBloqueiaNaveAltaDemaisParaAbertura() throws Exception {
        posicionar(missao, 0, 11, 36, 0, 0, 18);
        missao.atualizar(0.2, new Entrada(1, 0, 0, false));
        assertTrue(missao.quadro().nave().z() <= 37.7 + 1e-7);
        assertEquals(85, missao.quadro().casco());
        missao.atualizar(0.3, new Entrada(1, 0, 0, false));
        assertEquals(85, missao.quadro().casco(), "contato contínuo respeita intervalo entre impactos");
    }

    @Test
    void versoDoTetoTambemBloqueia() throws Exception {
        posicionar(missao, 0, 11, 50, 0, 0, -18);
        missao.atualizar(0.2, new Entrada(-1, 0, 0, false));
        assertTrue(missao.quadro().nave().z() >= 48.3 - 1e-7);
        assertEquals(85, missao.quadro().casco());
    }

    @Test
    void pilaresBloqueiamVooBaixo() throws Exception {
        posicionar(missao, 9.5, 8, 36, 0, 0, 18);
        missao.atualizar(0.2, new Entrada(1, 0, 0, false));
        assertTrue(missao.quadro().nave().z() <= 37.7 + 1e-7);
        assertEquals(85, missao.quadro().casco());
    }

    @Test
    void pilarBloqueiaSaidaLateralDaAbertura() throws Exception {
        posicionar(missao, 6.4, 8, 43, 18, 0, 0);
        campo(missao, "rumo", 90.0);
        missao.atualizar(0.1, new Entrada(1, 0, 0, false));
        assertTrue(missao.quadro().nave().x() <= 6.7 + 1e-7);
        assertEquals(85, missao.quadro().casco());
    }

    @Test
    void pilarBloqueiaEntradaLateralExterna() throws Exception {
        posicionar(missao, -13, 8, 43, 18, 0, 0);
        campo(missao, "rumo", 90.0);
        missao.atualizar(0.1, new Entrada(1, 0, 0, false));
        assertTrue(missao.quadro().nave().x() <= -12.3 + 1e-7);
        assertEquals(85, missao.quadro().casco());
    }

    @Test
    void tetoImpedeSubirPelaAbertura() throws Exception {
        posicionar(missao, 0, 9, 43, 0, 8, 0);
        missao.atualizar(0.1, new Entrada(0, 0, 1, false));
        assertTrue(missao.quadro().nave().y() <= 9.2 + 1e-7);
        assertEquals(85, missao.quadro().casco());
        assertFalse(missao.quadro().nave().pousada());
    }

    @Test
    void cairSobreArcoDestroiSemPousar() throws Exception {
        posicionar(missao, 0, 17.3, 43, 0, -4, 0);
        missao.atualizar(0.1, new Entrada(0, 0, -1, false));
        assertTrue(missao.quadro().nave().y() >= 17.1 - 1e-7);
        assertEquals(0, missao.quadro().nave().vy());
        assertEquals(0, missao.quadro().casco());
        assertEquals(Estado.DERROTA, missao.quadro().estado());
        assertFalse(missao.quadro().nave().pousada());
    }

    @Test
    void aberturaReduzVentoDaTempestadeParaUmQuinto() throws Exception {
        MissaoResgate3D exposta = new MissaoResgate3D();
        posicionar(missao, 0, 8, 43, 0, 0, 0);
        posicionar(exposta, 0, 8, 30, 0, 0, 0);
        campo(missao, "passos", 12000);
        campo(exposta, "passos", 12000);
        missao.atualizar(0.4, Entrada.PARADA);
        exposta.atualizar(0.4, Entrada.PARADA);
        assertEquals(exposta.quadro().nave().vx() * 0.2, missao.quadro().nave().vx(), 1e-8);
        assertEquals(exposta.quadro().nave().vz() * 0.2, missao.quadro().nave().vz(), 1e-8);
        assertEquals(100, missao.quadro().casco());
    }

    @Test
    void entradaLegadaDeFreioNaoAlteraAbrigo() throws Exception {
        MissaoResgate3D exposta = new MissaoResgate3D();
        posicionar(missao, 0, 8, 43, 0, 0, 0);
        posicionar(exposta, 0, 8, 30, 0, 0, 0);
        campo(missao, "passos", 12000);
        campo(exposta, "passos", 12000);
        Entrada freio = new Entrada(0, 0, 0, true);
        missao.atualizar(0.4, freio);
        exposta.atualizar(0.4, freio);
        assertEquals(exposta.quadro().nave().vx() * .2, missao.quadro().nave().vx(), 1e-8);
        assertEquals(exposta.quadro().nave().vz() * .2, missao.quadro().nave().vz(), 1e-8);
    }

    // Estado inicial controlado sem acrescentar comandos de teleporte à API pública do jogo.
    private static void posicionar(MissaoResgate3D jogo, double x, double y, double z,
                                   double vx, double vy, double vz) throws Exception {
        campo(jogo, "pousadaEm", null);
        campo(jogo, "x", x);
        campo(jogo, "y", y);
        campo(jogo, "z", z);
        campo(jogo, "vx", vx);
        campo(jogo, "vy", vy);
        campo(jogo, "vz", vz);
    }

    private static void campo(MissaoResgate3D jogo, String nome, Object valor) throws Exception {
        Field campo = MissaoResgate3D.class.getDeclaredField(nome);
        campo.setAccessible(true);
        campo.set(jogo, valor);
    }
}
