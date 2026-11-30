package br.edu.unifor.missaomarte.resgate3d;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;

class ControleDeInclinacaoTeste {
 @Test void segurarJoystickNaoAcumulaGiros() throws Exception {
  var m=noAr();
  for(int i=0;i<250;i++){
   passo(m,new Entrada(1,0,0,false),.01);
   assertTrue(inclinacao(m)<=35.00001);
  }
  assertEquals(35,m.quadro().nave().inclinacaoFrente(),.01);
 }
 @Test void limiteValeParaDiagonalInteira() throws Exception {
  var m=noAr();
  for(int i=0;i<200;i++){
   passo(m,new Entrada(1,1,0,false),.01);
   assertTrue(inclinacao(m)<=35.00001);
  }
  assertEquals(35,inclinacao(m),.01);
  assertTrue(m.quadro().nave().inclinacaoFrente()>20);
  assertTrue(m.quadro().nave().inclinacaoLateral()>20);
 }
 @Test void soltarEndireitaSemCancelarQuedaOuInercia() throws Exception {
  var m=noAr();campo(m,"inclinacaoFrente",35.0);campo(m,"vx",4.0);campo(m,"vy",-2.0);
  var original=noAr();campo(original,"vx",4.0);campo(original,"vy",-2.0);
  for(int i=0;i<60;i++) {passo(m,Entrada.PARADA,.01);original.atualizar(.01,Entrada.PARADA);}
  assertTrue(inclinacao(m)<1);
  assertEquals(original.quadro().nave().vx(),m.quadro().nave().vx(),1e-10);
  assertEquals(original.quadro().nave().vy(),m.quadro().nave().vy(),1e-10);
  assertTrue(m.quadro().nave().vy()<-2);
  assertEquals(100,m.quadro().combustivel());
 }
 @Test void recuperaNaveInvertidaSuavemente() throws Exception {
  var m=noAr();campo(m,"inclinacaoLateral",180.0);
  for(int i=0;i<220;i++) {
   double anterior=m.quadro().nave().inclinacaoLateral();passo(m,Entrada.PARADA,.01);
   assertTrue(Math.abs(Math.IEEEremainder(m.quadro().nave().inclinacaoLateral()-anterior,360))<=1.200001);
  }
  assertTrue(inclinacao(m)<1);
 }
 @Test void centroDoJoystickPermiteAjustesMenores() throws Exception {
  var m=noAr();for(int i=0;i<100;i++)passo(m,new Entrada(.2,0,0,false),.01);
  assertTrue(inclinacao(m)>0);assertTrue(inclinacao(m)<4);
 }
 @Test void controleNaoAcionaMotorNemCriaFreio() throws Exception {
  var m=noAr();var e=ControleDeInclinacao.aplicar(m.quadro().nave(),new Entrada(.5,-.5,1,true),.03);
  assertEquals(1,e.vertical());assertFalse(e.freio());
  assertEquals(Entrada.PARADA,ControleDeInclinacao.aplicar(m.quadro().nave(),Entrada.PARADA,0));
 }
 private static void passo(MissaoResgate3D m,Entrada entrada,double dt){m.atualizar(dt,ControleDeInclinacao.aplicar(m.quadro().nave(),entrada,dt));}
 private static double inclinacao(MissaoResgate3D m){var n=m.quadro().nave();return Math.toDegrees(Math.acos(Math.cos(Math.toRadians(n.inclinacaoFrente()))*Math.cos(Math.toRadians(n.inclinacaoLateral()))));}
 private static MissaoResgate3D noAr() throws Exception {var m=new MissaoResgate3D();campo(m,"pousadaEm",null);campo(m,"y",25.0);return m;}
 private static void campo(Object o,String nome,Object v) throws Exception {Field f=o.getClass().getDeclaredField(nome);f.setAccessible(true);f.set(o,v);}
}
