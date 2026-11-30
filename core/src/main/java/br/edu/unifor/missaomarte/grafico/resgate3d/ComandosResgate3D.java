package br.edu.unifor.missaomarte.grafico.resgate3d;

import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Entrada;
import java.util.HashMap;
import java.util.Map;

/** Combina teclado e dedos independentes, sem soltar o comando de outro dispositivo. */
public final class ComandosResgate3D {
    public enum Botao { ACELERAR, RECUAR, ESQUERDA, DIREITA, SUBIR }
    private final Map<Integer, Botao> teclas = new HashMap<>();
    private final Map<Integer, Botao> dedos = new HashMap<>();
    public void pressionar(Botao botao) { pressionar(-1 - botao.ordinal(), botao); }
    public void pressionar(int tecla, Botao botao) { teclas.put(tecla, botao); }
    public void soltar(Botao botao) { soltar(-1 - botao.ordinal()); }
    public void soltar(int tecla) { teclas.remove(tecla); }
    public void tocar(int dedo, Botao botao) { if (botao == null) dedos.remove(dedo); else dedos.put(dedo, botao); }
    public void soltarToque(int dedo) { dedos.remove(dedo); }
    public void limpar() { teclas.clear(); dedos.clear(); }
    private boolean ativo(Botao botao) { return teclas.containsValue(botao) || dedos.containsValue(botao); }
    private int eixo(Botao positivo, Botao negativo) { return (ativo(positivo) ? 1 : 0) - (ativo(negativo) ? 1 : 0); }
    public Entrada entrada() { return new Entrada(eixo(Botao.ACELERAR, Botao.RECUAR), eixo(Botao.ESQUERDA, Botao.DIREITA), ativo(Botao.SUBIR) ? 1 : 0, false); }
}
