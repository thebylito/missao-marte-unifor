package br.edu.unifor.missaomarte.grafico.resgate3d;

import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Entrada;

/** Conversão dos comandos para o referencial estável da visão. Não aplica forças nem altera a simulação. */
public final class OrientacaoDaCamera {
    private OrientacaoDaCamera() {}
    /** Direita da câmera olhando +Z é -X. Normaliza diagonais antes de girar os eixos. */
    public static Entrada noMundo(Entrada tela, double rumo) {
        double f=tela.avanco(),l=tela.giro(),modulo=Math.hypot(f,l);
        if(modulo>1){f/=modulo;l/=modulo;}
        double a=Math.toRadians(rumo),s=Math.sin(a),c=Math.cos(a);
        double frente=f*c-l*s,lado=l*c+f*s;
        return new Entrada(zero(frente),zero(lado),tela.vertical(),false);
    }
    private static double zero(double n) { return Math.abs(n)<1e-12?0:n; }
}
