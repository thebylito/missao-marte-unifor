package ensaio;

import br.edu.unifor.missaomarte.aplicacao.*;
import br.edu.unifor.missaomarte.dominio.RegistroRanking;
import br.edu.unifor.missaomarte.grafico.*;
import br.edu.unifor.missaomarte.grafico.online.*;
import br.edu.unifor.missaomarte.grafico.resgate3d.TelaResgate3D;
import br.edu.unifor.missaomarte.grafico.resgate3d.OrientacaoDaCamera;
import br.edu.unifor.missaomarte.grafico.telas.*;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D;
import com.badlogic.gdx.*;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import java.nio.file.Path;
import java.util.*;

/** Ensaio OpenGL offline: só comanda a entrada pública; sem teleporte ou alteração dos campos da missão. */
public final class PilotoResgate3D extends MissaoMarteGame {
    private final MissaoResgate3D missao = new MissaoResgate3D();
    private com.badlogic.gdx.graphics.profiling.GLProfiler profiler;
    private long quadros3D, chamadas3D;
    @Override public void create() { super.create();profiler=new com.badlogic.gdx.graphics.profiling.GLProfiler(Gdx.graphics);profiler.enable(); }
    private final Set<Integer> pressionadas = new HashSet<>();
    private final Set<String> fotos = new HashSet<>();
    private final String pasta;
    private final boolean toque;
    private final double inicio;
    private int etapa, quadros, perna, fase, quadrosResultado;
    private double espera, modulacao;
    private boolean joystickPressionado;
    private byte[] imagemAntesDoContexto;
    private double velocidadeAoSoltar=Double.NaN;
    private final String[] rota;

    PilotoResgate3D(String pasta,boolean toque) {
        super(servicos(), new Plataforma(true,ConfiguracaoDoServidor.emMemoria("http://127.0.0.1:1"),
            SessaoGuardada.emMemoria(),Path.of(pasta,"historia")));
        this.pasta=pasta;this.toque=true;
        inicio=toque?121:0;
        rota=Boolean.getBoolean("ensaio.camera")?new String[]{"aurora","base"}:new String[]{"aurora","base","canion","base","posto","base"};
        if(toque)missao.atualizar(inicio,MissaoResgate3D.Entrada.PARADA);
    }
    private static ServicosDoJogo servicos() {
        RepositorioRanking memoria=new RepositorioRanking() {
            public List<RegistroRanking> carregar(){return List.of();}
            public void salvar(List<RegistroRanking> r){}
            public void apagar(){}
        };
        return new ServicosDoJogo(new GeradorDeMissao(new Random(3)),new ServicoRanking(memoria,Relogio.DO_SISTEMA),Relogio.DO_SISTEMA);
    }
    private void tecla(int k) {var p=Gdx.input.getInputProcessor();p.keyDown(k);Gdx.input.getInputProcessor().keyUp(k);}
    private void aplicar(double frente,double lateral,boolean motor) {
        // O piloto calcula forças no mundo; envia a entrada equivalente no referencial visível.
        var camera=(TelaResgate3D)getScreen();
        var tela=OrientacaoDaCamera.noMundo(new MissaoResgate3D.Entrada(frente,lateral,motor?1:0,false),-camera.rumoDaCamera());
        double vx=-tela.giro(),vy=tela.avanco(),mag=Math.hypot(vx,vy);
        if(mag>1){vx/=mag;vy/=mag;mag=1;}
        float raw=(float)(mag==0?0:.15+.85*mag);
        float jx=140+(mag==0?0:(float)(vx/mag)*raw*96);
        float jy=140+(mag==0?0:(float)(vy/mag)*raw*96);
        int px=Math.round(jx*Gdx.graphics.getWidth()/800f),py=Math.round((600-jy)*Gdx.graphics.getHeight()/600f);
        if(mag>.0001) {
            if(!joystickPressionado)Gdx.input.getInputProcessor().touchDown(Math.round(140*Gdx.graphics.getWidth()/800f),Math.round(460*Gdx.graphics.getHeight()/600f),10,0);
            Gdx.input.getInputProcessor().touchDragged(px,py,10);
        } else if(joystickPressionado)Gdx.input.getInputProcessor().touchUp(px,py,10,0);
        joystickPressionado=mag>.0001;
        int mx=Math.round(704*Gdx.graphics.getWidth()/800f),my=Math.round(497*Gdx.graphics.getHeight()/600f);
        if(motor&&pressionadas.add(Keys.SPACE))Gdx.input.getInputProcessor().touchDown(mx,my,3,0);
        if(!motor&&pressionadas.remove(Keys.SPACE))Gdx.input.getInputProcessor().touchUp(mx,my,3,0);
    }
    private void foto(String nome) {
        if(!fotos.add(nome))return;
        Pixmap p=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        var b=p.getPixels();for(int i=3;i<b.limit();i+=4)b.put(i,(byte)255);
        PixmapIO.writePNG(Gdx.files.absolute(pasta+"/"+nome+".png"),p,-1,true);p.dispose();
        System.out.println("PRINT "+nome+" "+missao.quadro());
        if(getScreen() instanceof TelaResgate3D tela)System.out.println("CAMERA rumo="+tela.rumoDaCamera());
        System.out.println("PERFIL fps="+Gdx.graphics.getFramesPerSecond()+" drawCallsMedios="+(quadros3D==0?0:chamadas3D/quadros3D));
    }
    private byte[] imagemAtual() {
        Pixmap p=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        byte[] dados=new byte[p.getPixels().remaining()];p.getPixels().get(dados);p.dispose();return dados;
    }
    private void conferirImagemRestaurada() {
        byte[] depois=imagemAtual();long soma=0,alterados=0;
        for(int i=0;i<depois.length;i+=4) {
            int maior=0;
            for(int c=0;c<3;c++){int d=Math.abs((depois[i+c]&255)-(imagemAntesDoContexto[i+c]&255));soma+=d;maior=Math.max(maior,d);}
            if(maior>5)alterados++;
        }
        double media=soma/(depois.length*.75),fracao=alterados/(depois.length/4.0);
        System.out.println("CONTEXTO_IMAGEM erroMedio="+media+" fracaoAlterada="+fracao);
        if(media>.25 || fracao>.005)throw new IllegalStateException("Imagem mudou após restaurar texturas");
    }
    private void perderTexturasDosEfeitos() {
        try {
            var campoCena=TelaResgate3D.class.getDeclaredField("cena");campoCena.setAccessible(true);
            var cena=campoCena.get(getScreen());var campoEfeitos=cena.getClass().getDeclaredField("efeitos");campoEfeitos.setAccessible(true);
            var efeitos=campoEfeitos.get(cena);
            for(String nome:new String[]{"ceu","fumaca","mira"}) {
                var campo=efeitos.getClass().getDeclaredField(nome);campo.setAccessible(true);
                Texture textura=(Texture)campo.get(efeitos);
                if(!textura.isManaged())throw new IllegalStateException("Textura não restaurável: "+nome);
                Gdx.gl.glDeleteTexture(textura.getTextureObjectHandle());
            }
            Texture.invalidateAllTextures(Gdx.app);
            for(String nome:new String[]{"ceu","fumaca","mira"}) {
                var campo=efeitos.getClass().getDeclaredField(nome);campo.setAccessible(true);
                Texture textura=(Texture)campo.get(efeitos);
                if(!Gdx.gl.glIsTexture(textura.getTextureObjectHandle()))throw new IllegalStateException("Textura não recriada: "+nome);
                textura.getTextureData().consumePixmap().getPixel(0,0);
            }
        } catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    @Override public void render() {
        // Mesmo código das telas, relógio fixo de 30 Hz para um ensaio reprodutível.
        if(getScreen()!=null)getScreen().render(1f/30);
        if(getScreen() instanceof TelaResgate3D) { quadros3D++;chamadas3D+=profiler.getDrawCalls(); }
        profiler.reset();
        quadros++;
        if(quadros>19000)throw new IllegalStateException("Ensaio excedeu limite: "+missao.quadro());
        if(etapa==0 && getScreen() instanceof TelaEntrada) {tecla(Keys.NUM_3);etapa=1;return;}
        if(etapa==1 && getScreen() instanceof TelaMenu) {
            foto("01-menu");trocarTela(new TelaResgate3D(this,missao));etapa=2;quadros=0;return;
        }
        if(etapa==2) {
            if(quadros==90)foto("00-introducao");
            if(quadros>600 && missao.quadro().tempo()==0)throw new IllegalStateException("Carregamento 3D não terminou");
            if(missao.quadro().tempo()<inicio+1)return;
            foto("02-base");tecla(Keys.ESCAPE);etapa=3;quadros=0;return;
        }
        if(etapa==3) {
            if(quadros==10) {
                foto("03-pausa");
                if(Boolean.getBoolean("ensaio.contexto")){imagemAntesDoContexto=imagemAtual();perderTexturasDosEfeitos();}
            }
            if(quadros==12 && Boolean.getBoolean("ensaio.contexto")) {
                foto("22-contexto-restaurado");conferirImagemRestaurada();System.out.println("CONTEXTO_TEXTURES_VALIDADO");Gdx.app.exit();return;
            }
            if(quadros==20){tecla(Keys.ENTER);etapa=4;}
            return;
        }
        if(etapa==4) {
            var q=missao.quadro();var n=q.nave();
            if(q.estado()!=MissaoResgate3D.Estado.EM_ANDAMENTO) {
                quadrosResultado++;
                if(Boolean.getBoolean("ensaio.colisao") && quadrosResultado==12) { foto("13-explosao");pause();resume(); }
                if(quadrosResultado<95)return;
                if(Boolean.getBoolean("ensaio.colisao")) {
                    if(q.estado()!=MissaoResgate3D.Estado.DERROTA || q.casco()!=0)throw new IllegalStateException("Queda não destruiu a nave: "+q);
                    foto("14-queda-fora");
                    var antesDaSaida=getScreen();
                    int px=Gdx.graphics.getWidth()/2,py=Math.round((600-220)*Gdx.graphics.getHeight()/600f);
                    Gdx.input.getInputProcessor().touchDown(px,py,0,0);
                    if(getScreen()==antesDaSaida)throw new IllegalStateException("Resultado travou após voltar do segundo plano");
                    System.out.println("QUEDA_FORA_VALIDADA");Gdx.app.exit();return;
                }
                foto(q.estado()==MissaoResgate3D.Estado.VITORIA?"10-vitoria":"10-falha");
                if(q.estado()!=MissaoResgate3D.Estado.VITORIA)throw new IllegalStateException(q.toString());
                tecla(Keys.R);etapa=5;quadros=0;return;
            }
            if(Boolean.getBoolean("ensaio.camera") && q.entregues()==1) {
                foto("16-retorno-base");System.out.println("CAMERA_RETORNO_VALIDADO");Gdx.app.exit();return;
            }
            if(n.y()>21)foto("04-em-voo");
            if(!n.pousada() && n.y()>5 && n.y()<7)foto("23-mira-decolagem");
            if(!n.pousada() && n.y()>5 && missao.plataformas().stream().noneMatch(
                    p->Math.hypot(n.x()-p.x(),n.z()-p.z())<p.raio()+4))foto("25-mira-terreno");
            if(!n.pousada() && n.vy()<0 && q.destino()!=null
                    && Math.hypot(n.x()-q.destino().x(),n.z()-q.destino().z())<3
                    && n.y()<q.destino().y()+5)foto("24-mira-aproximacao");
            if(quadros%600==0)System.out.println("PILOTO etapa="+perna+" fase="+fase+" "+q);
            double rumoVisao=((TelaResgate3D)getScreen()).rumoDaCamera();
            if(n.y()>15 && Math.abs(rumoVisao)>65)foto("15-camera-curva");
            if(n.y()>15 && Math.abs(rumoVisao)>145)foto("16-camera-retorno");
            if(q.progressoEmbarque()>.9)foto("07-rampa-"+n.plataformaId());
            if(q.progressoEmbarque()>.6) {
                foto("05-embarque-"+n.plataformaId());
                if(Boolean.getBoolean("ensaio.rapido")) { System.out.println("RECAPTURA_VISUAL_OK");Gdx.app.exit();return; }
            }
            if(q.entregues()==2)foto("08-primeira-entrega");
            if(Boolean.getBoolean("ensaio.colisao")) { aplicar(q.tempo()>=2 && q.tempo()<5?1:0,0,q.tempo()<5);return; }
            if(Boolean.getBoolean("ensaio.inclinacao")) {
                double t=q.tempo();
                if(t<2.4)aplicar(0,0,true);
                else if(t<3.2)aplicar(0,-1,true);
                else {
                    if(Double.isNaN(velocidadeAoSoltar)){velocidadeAoSoltar=n.vx();foto("17-inclinacao-limitada");}
                    aplicar(0,0,false);
                    double inclinacao=Math.toDegrees(Math.acos(Math.cos(Math.toRadians(n.inclinacaoFrente()))*Math.cos(Math.toRadians(n.inclinacaoLateral()))));
                    if(t>4 && !fotos.contains("18-soltar-endireita")) {
                        if(inclinacao>1 || Math.abs(n.vx())<Math.abs(velocidadeAoSoltar)*.9)throw new IllegalStateException("Retorno à vertical cancelou inércia: "+q);
                        foto("18-soltar-endireita");
                    }
                    if(t>7) {
                        if(n.vy()>=0 || n.motorLigado() || inclinacao>1)throw new IllegalStateException("Motor solto não permitiu queda: "+q);
                        foto("19-gravidade-preservada");System.out.println("INCLINACAO_JOYSTICK_VALIDADA");Gdx.app.exit();
                    }
                }
                return;
            }
            pilotar();return;
        }
        if(etapa==5 && quadros>90) {
            foto("11-reinicio");tecla(Keys.ESCAPE);
            var p=Gdx.input.getInputProcessor();
            int x=Gdx.graphics.getWidth()/2,y=(int)(Gdx.graphics.getHeight()*(600-222)/600f);
            p.touchDown(x,y,0,0);Gdx.input.getInputProcessor().touchUp(x,y,0,0);
            etapa=6;quadros=0;return;
        }
        if(etapa==6 && quadros>15) {
            if(!(getScreen() instanceof TelaMenu))throw new IllegalStateException("Retorno ao menu falhou");
            foto("12-menu-preservado");
            System.out.println("RESGATE_3D_VALIDADO: missão completa, pausa, reinício e retorno; toque="+toque);
            Gdx.app.exit();
        }
    }
    private void pilotar() {
        var q=missao.quadro();var n=q.nave();
        if(perna>=rota.length)return;
        var alvo=missao.plataformas().stream().filter(p->p.id().equals(rota[perna])).findFirst().orElseThrow();
        if(n.pousada() && alvo.id().equals(n.plataformaId())) {
            aplicar(0,0,false);espera+=1.0/30;
            foto("06-pouso-"+alvo.id());
            if(espera>(alvo.base()?4:3.5)){perna++;espera=0;fase=0;}
            return;
        }
        double alvoX=alvo.x(),alvoZ=alvo.z();
        var anterior=missao.plataformas().stream().filter(p->p.id().equals(perna==0?"base":rota[perna-1])).findFirst().orElseThrow();
        boolean cruzaArco=(anterior.z()<43)!=(alvo.z()<43);
        if(cruzaArco && fase==0) {
            double viaX=(anterior.base()?alvo.x():anterior.x())>0?18:-18,viaZ=alvo.z()>43?51:35;
            if(Math.hypot(viaX-n.x(),viaZ-n.z())<3)fase=1;
            else {alvoX=viaX;alvoZ=viaZ;}
        }
        double distancia=Math.hypot(alvoX-n.x(),alvoZ-n.z());
        double altura=Math.min(23,(fase==0 && cruzaArco ? 23 : alvo.y()+1+distancia*.9));
        double limite=distancia<6?2:5.5;
        double alvoVx=limitar((alvoX-n.x())*.6,-limite,limite);
        double alvoVz=limitar((alvoZ-n.z())*.6,-limite,limite);
        double ax=limitar((alvoVx-n.vx())*1.4,-2.5,2.5);
        double az=limitar((alvoVz-n.vz())*1.4,-2.5,2.5);
        double alvoVy=limitar((altura-n.y())*.8,-1.5,4);
        double ay=limitar((alvoVy-n.vy())*1.7,-2.35,3.0);
        if(q.tempestade()) {
            double t=q.tempo()+1.0/30-120;
            ax-=.18+.12*Math.sin(t*.75);az-=.14*Math.cos(t*.48);
        }
        double fy=2.75+ay;
        double frente=limitar(Math.toDegrees(Math.atan2(az,Math.hypot(ax,fy))),-35,35);
        double lateral=limitar(Math.toDegrees(Math.atan2(ax,fy)),-35,35);
        // Traduz a atitude física planejada para o novo joystick de inclinação.
        double x=Math.sin(Math.toRadians(lateral))*Math.cos(Math.toRadians(frente));
        double z=Math.sin(Math.toRadians(frente));
        double raio=Math.hypot(x,z);
        double angulo=Math.toDegrees(Math.asin(Math.min(1,raio)));
        double intensidade=Math.pow(Math.min(1,angulo/35),1.0/1.5);
        double comandoFrente=raio==0?0:intensidade*z/raio;
        double comandoLateral=raio==0?0:intensidade*x/raio;
        double duty=limitar(fy/(7.25*Math.max(.15,Math.cos(Math.toRadians(n.inclinacaoFrente()))*Math.cos(Math.toRadians(n.inclinacaoLateral())))),0,1);
        modulacao+=duty;boolean motor=modulacao>=1;if(motor)modulacao--;
        aplicar(comandoFrente,comandoLateral,motor);
    }
    private static double limitar(double n,double min,double max){return Math.max(min,Math.min(max,n));}
    public static void main(String[] args) {
        var c=new Lwjgl3ApplicationConfiguration();c.setTitle("Operação Resgate 3D — ensaio");
        c.setWindowedMode(1280,960);c.setForegroundFPS(60);c.setIdleFPS(60);c.useVsync(false);
        new Lwjgl3Application(new PilotoResgate3D(Path.of(args[0]).toAbsolutePath().toString(),args.length>1),c);
    }
}
