package br.edu.unifor.missaomarte.grafico.resgate3d;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Entrada;

class OrientacaoDaCameraTeste {
 @Test void referenciaDaTelaValeNosQuatroQuadrantesDuranteAOrbita() {
  for(double rumo:new double[]{0,45,90,135,180,-90,-179}) {
   double s=Math.sin(Math.toRadians(rumo)),c=Math.cos(Math.toRadians(rumo));
   var frente=OrientacaoDaCamera.noMundo(new Entrada(1,0,1,false),rumo);
   assertEquals(s,frente.giro(),1e-9);assertEquals(c,frente.avanco(),1e-9);
   var direita=OrientacaoDaCamera.noMundo(new Entrada(0,-1,0,false),rumo);
   assertEquals(-c,direita.giro(),1e-9);assertEquals(s,direita.avanco(),1e-9);
   assertEquals(1,frente.vertical());assertFalse(frente.freio());
   var volta=OrientacaoDaCamera.noMundo(OrientacaoDaCamera.noMundo(new Entrada(.3,-.7,1,false),rumo),-rumo);
   assertEquals(.3,volta.avanco(),1e-9);assertEquals(-.7,volta.giro(),1e-9);
  }
 }
 @Test void diagonalNaoAmplificaRotacaoENeutroNaoAcionaMotor() {
  var e=OrientacaoDaCamera.noMundo(new Entrada(1,1,0,false),45);
  assertEquals(1,Math.hypot(e.avanco(),e.giro()),1e-9);
  assertEquals(Entrada.PARADA,OrientacaoDaCamera.noMundo(Entrada.PARADA,90));
 }
}
