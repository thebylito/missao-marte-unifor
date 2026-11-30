package br.edu.unifor.missaomarte.grafico.resgate3d;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D;
import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TelaResgate3DControlesTeste {
 @Test void naoOfereceComandosArtificiaisDeDescerOuFrear() {
  var tela=new TelaResgate3D(null,new MissaoResgate3D());var entrada=tela.entrada();
  assertFalse(entrada.keyDown(Keys.C));assertFalse(entrada.keyDown(Keys.SHIFT_LEFT));
 }
}
