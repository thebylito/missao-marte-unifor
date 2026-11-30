package br.edu.unifor.missaomarte.grafico.resgate3d;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class DirecaoDaApresentacaoTeste {
 @Test void introducaoTerminaEmCincoSegundosSemExigirTecla() {
  var d=new DirecaoDaApresentacao();assertTrue(d.emIntroducao());
  d.atualizar(4,false);assertTrue(d.emIntroducao());assertEquals(.8f,d.progressoIntroducao(),.001f);
  d.atualizar(1,false);assertFalse(d.emIntroducao());assertEquals(1,d.progressoIntroducao());
 }
 @Test void pausaCongelaIntroducaoEComandoPodePular() {
  var d=new DirecaoDaApresentacao();d.atualizar(2,false);d.atualizar(30,true);
  assertEquals(.4f,d.progressoIntroducao(),.001f);d.iniciarVoo();assertFalse(d.emIntroducao());
 }
 @Test void valoresInvalidosNaoCorrompemTempo() {
  var d=new DirecaoDaApresentacao();d.atualizar(Float.NaN,false);d.atualizar(-2,false);
  assertEquals(0,d.progressoIntroducao());
 }
}
