package br.edu.unifor.missaomarte.grafico.resgate3d;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import br.edu.unifor.missaomarte.grafico.resgate3d.ComandosResgate3D.Botao;

class ComandosResgate3DTeste {
    @Test void soltarUmDedoNaoCancelaOutroNemOTeclado() {
        var c = new ComandosResgate3D();
        c.pressionar(Botao.SUBIR);c.tocar(0, Botao.SUBIR);c.tocar(1, Botao.ACELERAR);
        c.soltarToque(0);
        assertEquals(1, c.entrada().vertical());assertEquals(1, c.entrada().avanco());
        c.soltar(Botao.SUBIR);assertEquals(0, c.entrada().vertical());
        c.soltarToque(1);assertEquals(0, c.entrada().avanco());
    }
    @Test void pausarOuPerderFocoLimpaTodosOsComandos() {
        var c = new ComandosResgate3D();
        c.pressionar(Botao.ACELERAR);c.pressionar(Botao.SUBIR);c.tocar(2, Botao.DIREITA);
        c.limpar();
        assertEquals(0, c.entrada().avanco());assertEquals(0, c.entrada().giro());
        assertEquals(0, c.entrada().vertical());assertFalse(c.entrada().freio());
    }
    @Test void arrastarTrocaSomenteOComandoDaqueleDedo() {
        var c = new ComandosResgate3D();
        c.tocar(0, Botao.ESQUERDA);c.tocar(1, Botao.SUBIR);c.tocar(0, Botao.DIREITA);
        assertEquals(-1, c.entrada().giro());assertEquals(1, c.entrada().vertical());
        c.tocar(0,null);assertEquals(0,c.entrada().giro());assertEquals(1,c.entrada().vertical());
    }
    @Test void soltarAliasNaoCancelaOutraTeclaFisicaPressionada() {
        var c = new ComandosResgate3D();
        c.pressionar(51, Botao.ACELERAR);c.pressionar(19, Botao.ACELERAR);
        c.soltar(19);assertEquals(1,c.entrada().avanco());
        c.pressionar(59, Botao.SUBIR);c.pressionar(60, Botao.SUBIR);
        c.soltar(60);assertEquals(1,c.entrada().vertical());
        c.limpar();assertEquals(0,c.entrada().avanco());assertFalse(c.entrada().freio());
    }
    @Test void esquerdaEDireitaSeguemOCampoDeVisaoDaNave() {
        var comandos=new ComandosResgate3D();
        var direita=new br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D();
        comandos.pressionar(Botao.DIREITA);direita.atualizar(.5,new br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Entrada(0,comandos.entrada().giro(),1,false));
        // Câmera atrás de +Z: sua direita é -X, logo o giro da direita precisa diminuir o rumo.
        assertTrue(direita.quadro().nave().inclinacaoLateral()<0,"direita deve apontar para -X");
        comandos.limpar();comandos.tocar(0,Botao.ESQUERDA);
        var esquerda=new br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D();
        esquerda.atualizar(.5,new br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Entrada(0,comandos.entrada().giro(),1,false));
        assertTrue(esquerda.quadro().nave().inclinacaoLateral()>0,"esquerda deve apontar para +X");
    }
}
