package br.edu.unifor.missaomarte.resgate3d;

import br.edu.unifor.missaomarte.pilotagem.ConfigDeVoo;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Entrada;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Nave;

/** Converte inclinação desejada em comandos angulares; não altera forças nem velocidades lineares. */
public final class ControleDeInclinacao {
    public static final double LIMITE_GRAUS = 35;
    private static final double GIRO_ORIGINAL = ConfigDeVoo.medio().giroGrausPorSegundo();
    private static final double RESPOSTA = 8;
    private static final double VELOCIDADE_MAXIMA = 120;
    private ControleDeInclinacao() {}

    public static Entrada aplicar(Nave nave, Entrada desejo, double delta) {
        if (!Double.isFinite(delta) || delta<=0) return new Entrada(0,0,desejo.vertical(),false);
        double dt=Math.min(delta,.1);
        double raio=Math.hypot(desejo.avanco(),desejo.giro());
        double angulo=Math.toRadians(LIMITE_GRAUS*Math.pow(Math.min(1,raio),1.5));
        double x=raio>0?desejo.giro()/raio*Math.sin(angulo):0;
        double z=raio>0?desejo.avanco()/raio*Math.sin(angulo):0;
        // O limite é um cone no espaço, inclusive nas diagonais.
        double frente=Math.toDegrees(Math.asin(z));
        double lateral=Math.toDegrees(Math.atan2(x,Math.cos(angulo)));
        double df=Math.IEEEremainder(frente-nave.inclinacaoFrente(),360);
        double dl=Math.IEEEremainder(lateral-nave.inclinacaoLateral(),360);
        double fator=(1-Math.exp(-RESPOSTA*dt))/dt;
        double vf=df*fator,vl=dl*fator;
        double modulo=Math.hypot(vf,vl);
        if(modulo>VELOCIDADE_MAXIMA){vf*=VELOCIDADE_MAXIMA/modulo;vl*=VELOCIDADE_MAXIMA/modulo;}
        return new Entrada(zero(vf/GIRO_ORIGINAL),zero(vl/GIRO_ORIGINAL),desejo.vertical(),false);
    }
    private static double zero(double n){return Math.abs(n)<1e-12?0:n;}
}
