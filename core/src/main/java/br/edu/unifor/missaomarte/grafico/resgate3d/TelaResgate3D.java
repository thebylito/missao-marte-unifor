package br.edu.unifor.missaomarte.grafico.resgate3d;

import br.edu.unifor.missaomarte.grafico.MissaoMarteGame;
import br.edu.unifor.missaomarte.grafico.apresentacao.Retangulo;
import br.edu.unifor.missaomarte.grafico.audio.Som;
import br.edu.unifor.missaomarte.grafico.telas.TelaBase;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D;
import br.edu.unifor.missaomarte.resgate3d.ControleDeInclinacao;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Estado;
import br.edu.unifor.missaomarte.grafico.resgate3d.ComandosResgate3D.Botao;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import java.util.List;
import java.util.Locale;

/** Modo independente: voo 3D, embarque e retorno à base, sem alterar ranking ou campanha. */
public final class TelaResgate3D extends TelaBase {
    private static final Color CIANO = new Color(.39f,.91f,.91f,1);
    private static final Retangulo CONTINUAR = new Retangulo(230,265,340,52);
    private static final Retangulo MENU = new Retangulo(230,196,340,52);
    private static final Retangulo PAUSA = new Retangulo(712,555,68,32);
    private List<Retangulo> areasDeToque() {
        var v=visivel();float direita=v.direita(),baixo=v.y();
        return List.of(new Retangulo(direita-164,baixo+48,136,110));
    }
    private static final List<Botao> BOTOES = List.of(Botao.SUBIR);
    private static final Retangulo INICIAR = new Retangulo(260,36,280,40);
    private static final Retangulo REPETIR = new Retangulo(230,128,340,48);
    private final JoystickVirtual joystick = new JoystickVirtual(140,140,96);
    private final DirecaoDaApresentacao apresentacao = new DirecaoDaApresentacao();
    private boolean ajuda;
    private float tempoVisual, tempoConclusao;
    private final MissaoResgate3D missao;
    private final ComandosResgate3D comandos = new ComandosResgate3D();
    private CenaResgate3D cena;
    private AudioDaNave audio;
    private boolean pronto, pausado, panoramica;
    private String falha;

    public TelaResgate3D(MissaoMarteGame jogo) { this(jogo, new MissaoResgate3D()); }
    public TelaResgate3D(MissaoMarteGame jogo, MissaoResgate3D missao) {
        super(jogo); this.missao = missao;
    }

    @Override public void show() {
        super.show();
        try { cena = new CenaResgate3D();audio = new AudioDaNave(); }
        catch (RuntimeException e) { registrarFalha(e); }
    }
    public double rumoDaCamera() { return cena==null?0:cena.rumoDaCamera(); }

    private void registrarFalha(RuntimeException e) {
        falha = "Não foi possível carregar o cenário 3D.";
        Gdx.app.error("Resgate3D", falha, e);
        limparControles();
    }
    @Override protected boolean mostrarFundo() { return false; }
    private boolean terminou() { return missao.quadro().estado() != Estado.EM_ANDAMENTO; }
    private boolean bloqueado() { return !pronto || pausado || terminou() || falha != null; }
    private void alternarPausa() { if (pronto && !terminou()) { pausado = !pausado; limparControles(); } }
    private void limparControles() { comandos.limpar();joystick.limpar(); }
    private void reiniciar() { jogo.trocarTela(new TelaResgate3D(jogo)); }

    @Override protected InputAdapter entrada() {
        return new InputAdapter() {
            @Override public boolean keyDown(int k) {
                if (k == Keys.ESCAPE) {
                    if (terminou() || falha != null) jogo.irParaMenu(); else alternarPausa();
                    return true;
                }
                if (k == Keys.R && (pausado || terminou() || falha != null)) { reiniciar(); return true; }
                if (k == Keys.ENTER && apresentacao.emIntroducao() && !pausado) { apresentacao.iniciarVoo();return true; }
                if (k == Keys.F1) { ajuda=!ajuda;return true; }
                if (k == Keys.ENTER && pausado) { alternarPausa(); return true; }
                if (k == Keys.V) { panoramica = !panoramica; return true; }
                if (k == Keys.M) { jogo.getSons().alternarMudo(); return true; }
                Botao b = botao(k);
                if (b != null && !bloqueado()) { apresentacao.iniciarVoo();comandos.pressionar(k,b); }
                return b != null;
            }
            @Override public boolean keyUp(int k) {
                Botao b = botao(k); if (b != null) comandos.soltar(k); return b != null;
            }
            @Override public boolean touchDown(int x,int y,int dedo,int botao) {
                float[] p = naTela(x,y);
                if (terminou() && tempoConclusao<=2.8f) return true;
                if (pausado || terminou() || falha != null) {
                    if (REPETIR.contem(p[0],p[1])) reiniciar();
                    else if (MENU.contem(p[0],p[1])) jogo.irParaMenu();
                    else if (CONTINUAR.contem(p[0],p[1])) { if (pausado) alternarPausa(); else reiniciar(); }
                    return true;
                }
                if (apresentacao.emIntroducao() && INICIAR.contem(p[0],p[1])) { apresentacao.iniciarVoo();return true; }
                if (PAUSA.contem(p[0],p[1])) { alternarPausa(); return true; }
                if (!bloqueado() && toque() && joystick.iniciar(dedo,p[0],p[1])) { apresentacao.iniciarVoo();return true; }
                if (!bloqueado() && toque()) { Botao b=noPonto(p);if(b!=null)apresentacao.iniciarVoo();comandos.tocar(dedo,b); }
                return true;
            }
            @Override public boolean touchDragged(int x,int y,int dedo) {
                if (!bloqueado() && toque()) { float[] p=naTela(x,y);if(!joystick.mover(dedo,p[0],p[1]))comandos.tocar(dedo,noPonto(p)); }
                return true;
            }
            @Override public boolean touchUp(int x,int y,int dedo,int botao) { joystick.soltar(dedo);comandos.soltarToque(dedo); return true; }
        };
    }
    private Botao noPonto(float[] p) {
        for (int i=0;i<areasDeToque().size();i++) if (areasDeToque().get(i).contem(p[0],p[1])) return BOTOES.get(i);
        return null;
    }
    private static Botao botao(int k) {
        return switch (k) {
            case Keys.W, Keys.UP -> Botao.ACELERAR;
            case Keys.S, Keys.DOWN -> Botao.RECUAR;
            case Keys.A, Keys.LEFT -> Botao.ESQUERDA;
            case Keys.D, Keys.RIGHT -> Botao.DIREITA;
            case Keys.SPACE, Keys.PAGE_UP -> Botao.SUBIR;
            default -> null;
        };
    }

    @Override protected void atualizar(float delta) {
        if (falha != null || cena == null) return;
        try {
            if (!pronto) { pronto = cena.carregar(); if (!pronto) return; cena.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight()); }
            float passo = Math.min(delta,.1f);
            var antes = missao.quadro();
            boolean introduzindo = apresentacao.emIntroducao();
            apresentacao.atualizar(passo,pausado);
            if (!pausado) tempoVisual += passo;
            if (!pausado && !introduzindo) {
                var e=comandos.entrada();
                var tela=new MissaoResgate3D.Entrada(e.avanco()+joystick.avanco(),e.giro()+joystick.giro(),e.vertical(),false);
                var desejo=OrientacaoDaCamera.noMundo(tela,rumoDaCamera());
                missao.atualizar(passo,ControleDeInclinacao.aplicar(antes.nave(),desejo,passo));
            }
            var q = missao.quadro();
            if(q.estado()!=Estado.EM_ANDAMENTO && !pausado)tempoConclusao+=passo;
            if (q.aBordo()>antes.aBordo() || q.entregues()>antes.entregues()) jogo.getSons().tocar(Som.EMBARQUE);
            if (q.casco()<antes.casco()) jogo.getSons().tocar(Som.COLISAO);
            if (q.avisoTempestade() && !antes.avisoTempestade()) jogo.getSons().tocar(Som.ALERTA);
            if (q.estado()!=antes.estado()) { limparControles(); jogo.getSons().tocar(q.estado()==Estado.VITORIA ? Som.VITORIA : Som.DERROTA); }
            cena.atualizar(missao,pausado?0:passo,panoramica,apresentacao.progressoIntroducao());
            if(audio!=null)audio.atualizar(q,pausado || jogo.getSons().isMudo());
        } catch (RuntimeException e) { registrarFalha(e); }
    }

    @Override protected void desenhar() {
        if (pronto && falha == null) {
            cena.desenhar();
            Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
            Gdx.gl.glDepthMask(true);
            usarCameraDaTela();
            if (apresentacao.emIntroducao()) desenharIntroducao(); else desenharHud();
        } else {
            lote().begin();
            escreverTitulo("OPERAÇÃO RESGATE 3D",400,CIANO,1.8f);
            escreverCentralizado(falha == null ? "Preparando Marte... " + (int)(100*(cena==null?0:cena.progresso()))+"%" : falha,342,Color.WHITE,1.1f);
            lote().end();
        }
        if (pausado || (terminou() && tempoConclusao>2.8f) || falha != null) desenharSobreposicao();
    }
    private void painel(float x,float y,float w,float h,float alpha) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
        formas().begin(ShapeType.Filled);formas().setColor(.025f,.045f,.065f,alpha);formas().rect(x,y,w,h);formas().end();
    }
    private void barra(float x,float y,float valor,Color cor) {
        formas().begin(ShapeType.Filled);formas().setColor(.10f,.15f,.18f,1);formas().rect(x,y,124,6);
        formas().setColor(cor);formas().rect(x,y,124*Math.max(0,valor)/100,6);formas().end();
    }
    private String n(double d) { return String.format(Locale.ROOT,"%.0f",d); }
    private void desenharIntroducao() {
        painel(0,0,800,168,.68f);
        lote().begin();
        escreverCentralizado("EXPEDIÇÃO 03  /  MARTE",158,CIANO,.80f);
        escreverTitulo("OPERAÇÃO AURORA",136,Color.WHITE,1.75f);
        escreverCentralizado("Três sinais de vida. Uma nave. Traga todos de volta.", 102,Color.LIGHT_GRAY,.9f);
        escreverCentralizado("A abertura termina automaticamente • ENTER ou comando para pilotar",18,Color.LIGHT_GRAY,.72f);
        lote().end();
        desenharBotoes(List.of(INICIAR),List.of("ASSUMIR COMANDO"),.9f);
    }
    private void desenharHud() {
        var q=missao.quadro();var nav=q.nave();var destino=q.destino();
        painel(0,544,800,56,.86f);
        barra(269,553,(float)q.combustivel(),q.combustivel()<25?Color.ORANGE:CIANO);
        barra(409,553,(float)q.casco(),q.casco()<40?Color.SALMON:Color.WHITE);
        lote().begin();
        escreverTitulo("OPERAÇÃO AURORA",20,583,Color.WHITE,1.1f);
        escrever("RESGATE  /  VALE AURORA",21,561,CIANO,.66f);
        escrever("COMB "+n(q.combustivel())+"%",270,578,CIANO,.81f);
        escrever("CASCO "+n(q.casco())+"%",410,578,Color.WHITE,.81f);
        escrever("SALVOS "+q.entregues()+"/3",553,583,Color.WHITE,.86f);
        escrever("A BORDO "+q.aBordo()+"/2",554,563,CIANO,.70f);
        int segundos=(int)Math.ceil(Math.max(0,300-q.tempo()));
        escrever(String.format(Locale.ROOT,"%02d:%02d",segundos/60,segundos%60),641,575,Color.WHITE,1.08f);
        lote().end();
        if(destino!=null) {
            painel(20,455,250,72,.66f);
            lote().begin();
            escrever(destino.base()?"RETORNO À BASE":"PRÓXIMO RESGATE",32,513,CIANO,.66f);
            escrever(destino.nome(),32,492,Color.WHITE,1.12f);
            escrever(destino.base()?"Pouse para entregar e reabastecer":"Pouse no círculo e aguarde o embarque",32,473,Color.LIGHT_GRAY,.67f);
            lote().end();
            desenharDestino(destino.x(),destino.y()+1,destino.z(),Math.hypot(nav.x()-destino.x(),nav.z()-destino.z()),destino.base());
        }
        painel(20,375,250,70,.57f);
        lote().begin();
        escreverComQuebra(q.mensagem(),32,431,224,Color.WHITE,.78f);
        escrever("ALT "+n(nav.y()-1.1)+" m  •  VERT "+n(nav.vy())+" m/s",32,409,CIANO,.75f);
        escrever("LATERAL "+n(Math.hypot(nav.vx(),nav.vz()))+" m/s  •  INCL "+n(Math.hypot(nav.inclinacaoFrente(),nav.inclinacaoLateral()))+"°",32,391,CIANO,.67f);
        if(q.tempestade() || q.avisoTempestade()) {
            escreverCentralizado(q.tempestade()?"TEMPESTADE  •  Compense o vento com inclinação e motor":"ALERTA  •  Uma tempestade se aproxima",521,Color.ORANGE,.85f);
        }
        lote().end();
        if(q.progressoEmbarque()>0) {
            formas().begin(ShapeType.Filled);formas().setColor(CIANO);formas().rect(20,375,(float)(250*q.progressoEmbarque()),3);formas().end();
        }
        if(q.estado()==Estado.VITORIA && tempoConclusao<=2.8f) {
            lote().begin();escreverTitulo("TRIPULAÇÃO A SALVO",192,CIANO,1.7f);escreverCentralizado("Todos voltaram para casa.",165,Color.WHITE,1);lote().end();
        }
        if(toque()) { desenharJoystick();desenharBotoes(areasDeToque(),List.of("MOTOR"),.82f); }
        else {
            lote().begin();
            if(ajuda || q.tempo()<14) escreverCentralizado("W/S frente/ré  •  A/D lados  •  Soltar endireita  •  ESPAÇO motor",50,Color.WHITE,.78f);
            escreverCentralizado("V câmera   F1 ajuda   ESC pausa   M som",25,Color.LIGHT_GRAY,.69f);
            lote().end();
        }
        desenharBotoes(List.of(PAUSA),List.of("PAUSA"),.64f);
        desenharRadar();
    }
    private void desenharJoystick() {
        Gdx.gl.glEnable(GL20.GL_BLEND);Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
        formas().begin(ShapeType.Filled);
        formas().setColor(.025f,.06f,.09f,.55f);formas().circle(joystick.x(),joystick.y(),joystick.raio(),48);
        formas().setColor(.38f,.9f,.92f,joystick.ativo()?.85f:.50f);formas().circle(joystick.manoplaX(),joystick.manoplaY(),joystick.raio()*.38f,32);
        formas().end();
        formas().begin(ShapeType.Line);formas().setColor(.38f,.9f,.92f,.9f);
        formas().circle(joystick.x(),joystick.y(),joystick.raio(),48);formas().end();
        lote().begin();escrever("FRENTE",joystick.x()-27,joystick.y()+joystick.raio()+13,CIANO,.68f);escrever("RÉ",joystick.x()-10,joystick.y()-joystick.raio()-17,CIANO,.68f);
        escrever("<",joystick.x()-joystick.raio()-15,joystick.y()+5,Color.WHITE,1);escrever(">",joystick.x()+joystick.raio()+7,joystick.y()+5,Color.WHITE,1);lote().end();
    }
    private void desenharDestino(double x,double y,double z,double distancia,boolean base) {
        var p=cena.projetar((float)x,(float)y,(float)z);
        var v=visivel();
        float px=v.x()+p.x*v.largura(),py=v.y()+p.y*v.altura();
        boolean atras=p.z<0;
        if(atras) {px=400;py=170;}
        px=Math.max(292,Math.min(638,px));py=Math.max(177,Math.min(490,py));
        if(distancia<7 && !atras)return;
        float pulso=9+2*(float)Math.sin(tempoVisual*3);
        formas().begin(ShapeType.Line);formas().setColor(base?Color.LIME:CIANO);
        formas().circle(px,py,pulso,24);formas().line(px-16,py,px-11,py);formas().line(px+11,py,px+16,py);formas().end();
        painel(px-53,py-32,106,17,.68f);
        lote().begin();escrever((atras?"ATRÁS  ":base?"BASE  ":"SOS  ")+n(distancia)+" m",px-44,py-20,Color.WHITE,.69f);lote().end();
    }
    private void desenharRadar() {
        float rx=668,ry=340;
        painel(rx,ry,112,153,.64f);
        var q=missao.quadro();
        formas().begin(ShapeType.Filled);
        for(var p:missao.plataformas()) {
            formas().setColor(p.base()?Color.WHITE:CIANO);
            formas().circle(rx+56+(float)p.x()*.70f,ry+29+(float)p.z()*.96f,2.6f,12);
        }
        float x=rx+56+(float)q.nave().x()*.70f,y=ry+29+(float)q.nave().z()*.96f;
        double a=Math.toRadians(rumoDaCamera());float dx=(float)Math.sin(a),dy=(float)Math.cos(a);
        formas().setColor(Color.ORANGE);
        formas().triangle(x+dx*6,y+dy*6,x-dy*3-dx*3,y+dx*3-dy*3,x+dy*3-dx*3,y-dx*3-dy*3);
        formas().end();
        lote().begin();escrever("VISÃO / N",rx+10,ry+141,Color.LIGHT_GRAY,.64f);lote().end();
    }
    private void desenharSobreposicao() {
        painel(0,0,800,600,.76f);
        boolean vitoria=missao.quadro().estado()==Estado.VITORIA;
        lote().begin();
        escreverTitulo(pausado?"MISSÃO PAUSADA":falha!=null?"CARREGAMENTO INTERROMPIDO":vitoria?"TRIPULAÇÃO A SALVO":"MISSÃO ENCERRADA",398,CIANO,1.8f);
        escreverCentralizado(pausado?"Joystick inclina; soltar endireita. Dose o MOTOR para pousar.":falha!=null?"Você pode tentar novamente ou retornar ao menu.":missao.quadro().mensagem(),350,Color.WHITE,1.0f);
        if (terminou()) escreverCentralizado("Resgatados: "+missao.quadro().entregues()+" / 3  •  Tempo: "+n(missao.quadro().tempo())+" s",326,Color.LIGHT_GRAY,1);
        lote().end();
        if(pausado)desenharBotoes(List.of(REPETIR),List.of("Recomeçar a demonstração  [R]"),.90f);
        desenharBotoes(List.of(CONTINUAR,MENU),List.of(pausado?"Continuar  [ENTER]":"Tentar novamente  [R]","Voltar ao menu"),1.1f);
    }
    @Override public void pause() { if(!terminou())pausado=true; limparControles(); }
    @Override public void hide() { limparControles();super.hide(); }
    @Override public void resize(int w,int h) { super.resize(w,h);joystick.reposicionar(visivel().x()+140,visivel().y()+140);if (cena!=null) cena.resize(w,h); }
    @Override public void dispose() { limparControles();if(audio!=null)audio.dispose();if(cena!=null)cena.dispose();super.dispose(); }
}
