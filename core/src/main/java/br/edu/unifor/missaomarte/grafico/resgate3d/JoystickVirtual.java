package br.edu.unifor.missaomarte.grafico.resgate3d;

/** Um dedo controla dois eixos, com zona morta e limite circular. Coordenadas Y crescem para cima. */
public final class JoystickVirtual {
    private float x, y;
    private final float raio;
    private int dedo = -1;
    private float dx, dy;
    public JoystickVirtual(float x, float y, float raio) { this.x=x;this.y=y;this.raio=raio; }
    public void reposicionar(float x,float y){this.x=x;this.y=y;limpar();}
    public boolean iniciar(int pointer,float px,float py) {
        if (dedo!=-1 || Math.hypot(px-x,py-y)>raio*1.35f) return false;
        dedo=pointer; mover(pointer,px,py); return true;
    }
    public boolean mover(int pointer,float px,float py) {
        if(pointer!=dedo || dedo==-1)return false;
        dx=(px-x)/raio;dy=(py-y)/raio;
        float tamanho=(float)Math.hypot(dx,dy);
        if(tamanho>1){dx/=tamanho;dy/=tamanho;}
        return true;
    }
    public void soltar(int pointer){if(pointer==dedo)limpar();}
    public void limpar(){dedo=-1;dx=dy=0;}
    public boolean ativo(){return dedo!=-1;}
    public float avanco(){return eixo(dy);}
    // Olhando para +Z, girar à direita diminui o rumo; mesma convenção do teclado.
    public float giro(){return -eixo(dx);}
    private float eixo(float valor){
        float tamanho=(float)Math.hypot(dx,dy);
        return tamanho<=.15f?0:valor*(tamanho-.15f)/(.85f*tamanho);
    }
    public float x(){return x;}
    public float y(){return y;}
    public float raio(){return raio;}
    public float manoplaX(){return x+dx*raio*.68f;}
    public float manoplaY(){return y+dy*raio*.68f;}
}
