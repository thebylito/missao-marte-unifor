package br.edu.unifor.missaomarte.grafico.resgate3d;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class JoystickVirtualTeste {
 @Test void cimaFrenteBaixoReEDireitaSegueConvencaoDaCamera() {
  var j=new JoystickVirtual(100,100,60);assertTrue(j.iniciar(2,100,100));
  j.mover(2,100,160);assertEquals(1,j.avanco(),.001);assertEquals(0,j.giro(),.001);
  j.mover(2,100,40);assertEquals(-1,j.avanco(),.001);
  j.mover(2,160,100);assertEquals(-1,j.giro(),.001);
  j.mover(2,40,100);assertEquals(1,j.giro(),.001);
 }
 @Test void zonaMortaEvitaDerivaELimiteDiagonalMantemMagnitudeUm() {
  var j=new JoystickVirtual(100,100,60);j.iniciar(0,100,100);j.mover(0,103,102);
  assertEquals(0,j.avanco(),.000001);assertEquals(0,j.giro(),.000001);
  j.mover(0,500,500);assertEquals(1,Math.hypot(j.avanco(),j.giro()),.001);
 }
 @Test void outroDedoNaoRoubaNemSoltaControle() {
  var j=new JoystickVirtual(100,100,60);assertFalse(j.iniciar(2,300,300));
  assertTrue(j.iniciar(2,100,100));assertFalse(j.iniciar(3,100,100));
  j.mover(2,100,160);j.soltar(3);assertEquals(1,j.avanco(),.001);
  j.soltar(2);assertEquals(0,j.avanco(),.000001);assertFalse(j.ativo());
 }
 @Test void pausaLimpaDirecaoEPermiteNovoDedo() {
  var j=new JoystickVirtual(100,100,60);j.iniciar(1,160,100);j.limpar();
  assertEquals(0,j.giro(),.000001);assertTrue(j.iniciar(2,100,100));
 }
}
