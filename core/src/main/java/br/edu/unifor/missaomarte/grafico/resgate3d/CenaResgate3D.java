package br.edu.unifor.missaomarte.grafico.resgate3d;

import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D;
import br.edu.unifor.missaomarte.grafico.apresentacao.AnimacaoDaNave;
import br.edu.unifor.missaomarte.grafico.apresentacao.PortaDaNave;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Nave;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Estado;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Passageiro;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Pouso;
import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.Situacao;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import net.mgsx.gltf.loaders.glb.GLBAssetLoader;
import net.mgsx.gltf.scene3d.attributes.FogAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import net.mgsx.gltf.scene3d.lights.DirectionalShadowLight;
import net.mgsx.gltf.scene3d.lights.DirectionalLightEx;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import net.mgsx.gltf.scene3d.scene.SceneManager;

import java.util.HashMap;
import java.util.Map;

/** Apresenta o estado da simulação em metros, com o rumo zero voltado para +Z. */
public final class CenaResgate3D implements Disposable {
    private static final String PASTA = "resgate3d/";
    private static final Color CEU = new Color(.76f, .46f, .30f, 1);
    private static final Color POEIRA = new Color(.56f, .34f, .22f, 1);

    private final AssetManager assets = new AssetManager();
    private final PerspectiveCamera camera = new PerspectiveCamera();
    private final Vector3 posicaoCamera = new Vector3();
    private final Vector3 alvoCamera = new Vector3();
    private final Vector3 focoSuave = new Vector3();
    private final Vector3 ancoraCamera = new Vector3();
    private final Vector3 candidatoCamera = new Vector3();
    private final Vector3 deslocamentoCamera = new Vector3();
    private final Vector3 escalaInterna = new Vector3(1, 1, 1), escalaExterna = new Vector3(1, 1, 1);
    private final Color ceuAtual = new Color(CEU);
    private final ColorAttribute corNeblina = new ColorAttribute(ColorAttribute.Fog, CEU);
    private final FogAttribute neblina = FogAttribute.createFog(90, 220, 1);
    private final Map<String, Pouso> locais = new HashMap<>();
    private final Map<String, Tripulante> tripulantes = new HashMap<>();
    private SceneManager cenas;
    private DirectionalShadowLight sol;
    private Scene nave;
    private Node exaustaoInterna, exaustaoExterna;
    private boolean pronto, mapaMontado, cameraInicializada, estavaPousada = true, explodiu, naveOculta;
    private final AnimacaoDaNave animacaoDaNave = new AnimacaoDaNave();
    private final PortaDaNave portaDaNave = new PortaDaNave();
    private float velocidadeVerticalAnterior;
    private float tempoExplosao;
    private float intensidadePoeira, tempoVisual, tempoFinal;
    private EfeitosResgate3D efeitos;
    private final DirectionalLightEx preenchimento = new DirectionalLightEx();

    public CenaResgate3D() {
        camera.fieldOfView = 58;
        camera.near = .15f;
        camera.far = 265;
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        assets.setLoader(SceneAsset.class, ".glb", new GLBAssetLoader(assets.getFileHandleResolver()));
        for (String nome : new String[]{"nave", "cenario", "base", "plataforma", "astronauta",
                "posto_aurora", "posto_canion", "posto_avancado"}) {
            assets.load(PASTA + nome + ".glb", SceneAsset.class);
        }
    }

    public boolean carregar() {
        if (pronto || !assets.update()) return pronto;
        cenas = new SceneManager(15);
        cenas.setCamera(camera);
        cenas.setAmbientLight(.29f);
        int mapaSombra = Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Android ? 1024 : 2048;
        sol = new DirectionalShadowLight(mapaSombra, mapaSombra, 68, 68, 1, 155);
        sol.set(new Color(1, .78f, .55f, 1), new Vector3(-.55f, -.72f, -.46f).nor(), 2.05f);
        preenchimento.set(new Color(.43f, .58f, .80f, 1), new Vector3(.5f, -.45f, .6f).nor(), .45f);
        cenas.environment.add(preenchimento);
        cenas.environment.add(sol);
        cenas.environment.set(new PBRFloatAttribute(PBRFloatAttribute.ShadowBias, .004f), corNeblina, neblina);
        cenas.addScene(instancia("cenario"));
        nave = instancia("nave");
        cenas.addScene(nave);
        exaustaoInterna = nave.modelInstance.getNode("exhaust_inner");
        exaustaoExterna = nave.modelInstance.getNode("exhaust_outer");
        if (exaustaoInterna != null) escalaInterna.set(exaustaoInterna.scale);
        if (exaustaoExterna != null) escalaExterna.set(exaustaoExterna.scale);
        efeitos = new EfeitosResgate3D(camera);
        visivel(exaustaoInterna, false);
        visivel(exaustaoExterna, false);
        pronto = true;
        return true;
    }

    public float progresso() { return assets.getProgress(); }

    private Scene instancia(String nome) {
        return new Scene(assets.get(PASTA + nome + ".glb", SceneAsset.class).scene);
    }

    private void montarMapa(MissaoResgate3D missao, MissaoResgate3D.Quadro quadro) {
        for (Pouso local : missao.plataformas()) {
            locais.put(local.id(), local);
            Scene plataforma = instancia(local.base() ? "base" : "plataforma");
            plataforma.modelInstance.transform.setToTranslation((float)local.x(), (float)local.y(), (float)local.z());
            cenas.addScene(plataforma);
            if (!local.base()) {
                String posto = switch (local.id()) {
                    case "aurora" -> "posto_aurora";
                    case "canion" -> "posto_canion";
                    default -> "posto_avancado";
                };
                Scene estacao = instancia(posto);
                estacao.modelInstance.transform.setToTranslation((float)local.x(), (float)local.y(), (float)local.z());
                cenas.addScene(estacao);
            }
        }
        for (Passageiro passageiro : quadro.passageiros()) {
            Tripulante tripulante = new Tripulante(instancia("astronauta"));
            tripulantes.put(passageiro.id(), tripulante);
            cenas.addScene(tripulante.cena);
        }
        mapaMontado = true;
    }

    public void atualizar(MissaoResgate3D missao, float delta, boolean panoramica) {
        atualizar(missao, delta, panoramica, 1);
    }

    /** introducao: zero inicia a órbita; um entrega a câmera de perseguição. */
    public void atualizar(MissaoResgate3D missao, float delta, boolean panoramica, float introducao) {
        if (!pronto) return;
        delta = MathUtils.clamp(delta, 0, .1f);
        tempoVisual += delta;
        var quadro = missao.quadro();
        if (!mapaMontado) montarMapa(missao, quadro);
        Nave voo = quadro.nave();
        float x = (float)voo.x(), y = (float)voo.y(), z = (float)voo.z(), rumo = (float)voo.rumo();
        float frenteX = MathUtils.sinDeg(rumo), frenteZ = MathUtils.cosDeg(rumo);
        float velocidade = (float)Math.hypot(voo.vx(), voo.vz());
        float solo = superficie(missao, x, z);
        if (!explodiu && quadro.estado() == Estado.DERROTA && quadro.casco() <= 0) {
            explodiu = true;
            efeitos.explodir(x, y, z, solo);
        }
        if (explodiu) tempoExplosao += delta;
        if (voo.pousada() && !estavaPousada) animacaoDaNave.pousar(Math.abs(velocidadeVerticalAnterior) / .05);
        estavaPousada = voo.pousada();
        velocidadeVerticalAnterior = (float)voo.vy();
        animacaoDaNave.atualizar(delta, voo.motorLigado() && !explodiu, voo.pousada() && "base".equals(voo.plataformaId()));
        float frente = (float)voo.inclinacaoFrente(), lateral = (float)voo.inclinacaoLateral();
        float escalaVertical = voo.pousada() ? 1 - animacaoDaNave.compressao() * .10f : 1;
        // A compressão abaixa a cabine, mas mantém os pés sobre o mesmo plano de pouso.
        nave.modelInstance.transform.setToTranslation(x, y + .9f - 1.1f * (1 - escalaVertical), z)
                .rotate(Vector3.Z, -lateral).rotate(Vector3.X, frente)
                .translate(0, -.9f, 0).scale(1, escalaVertical, 1);
        if (!explodiu) atualizarPorta(delta, voo.pousada(), quadro.progressoEmbarque() > 0);
        for (Passageiro p : quadro.passageiros()) {
            atualizarPassageiro(tripulantes.get(p.id()), locais.get(p.plataformaId()), p, voo, frenteX, frenteZ, delta);
        }
        if (!explodiu || !cameraInicializada) {
            atualizarCamera(missao, voo, quadro.estado(), delta, panoramica, introducao, velocidade);
        }
        sol.setCenter(x + 7 * frenteX, y, z + 7 * frenteZ);
        float alvoPoeira = quadro.tempestade() ? 1 : quadro.avisoTempestade() ? .22f : 0;
        intensidadePoeira = MathUtils.lerp(intensidadePoeira, alvoPoeira, suave(1, delta));
        ceuAtual.set(CEU).lerp(POEIRA, intensidadePoeira);
        corNeblina.color.set(ceuAtual);
        neblina.set(MathUtils.lerp(95, 20, intensidadePoeira), MathUtils.lerp(235, 95, intensidadePoeira), 1);
        float potencia = explodiu ? 0 : animacaoDaNave.motor();
        efeitos.atualizar(delta, x, y, z, solo, potencia, intensidadePoeira);
        efeitos.indicarPouso(x, z, solo, !voo.pousada() && quadro.estado() == Estado.EM_ANDAMENTO);
        cenas.update(delta);
        animarExaustao(exaustaoInterna, escalaInterna, potencia, .7f);
        animarExaustao(exaustaoExterna, escalaExterna, potencia, 0);
        nave.modelInstance.calculateTransforms();
        if (explodiu && tempoExplosao >= .12f && !naveOculta) {
            for (Node raiz : nave.modelInstance.nodes) visivelRecursivo(raiz, false);
            naveOculta = true;
        }
    }

    private static float suave(float rapidez, float delta) { return 1 - (float)Math.exp(-rapidez * delta); }

    private float superficie(MissaoResgate3D missao, float x, float z) {
        for (Pouso p : missao.plataformas()) {
            if (Math.hypot(x - p.x(), z - p.z()) < p.raio() + .4) return (float)p.y();
        }
        return 0;
    }

    private void animarExaustao(Node no, Vector3 escala, float potencia, float fase) {
        if (no == null) return;
        visivel(no, potencia > 0);
        float pulsacao = 1 + .09f * MathUtils.sin(tempoVisual * 31 + fase);
        no.scale.set(escala.x * (.8f + potencia * .2f), escala.y * (.55f + potencia * .9f) * pulsacao,
                escala.z * (.8f + potencia * .2f));
    }

    private void atualizarCamera(MissaoResgate3D missao, Nave voo, Estado estado, float delta,
                                 boolean panoramica, float introducao, float velocidade) {
        float x = (float)voo.x(), y = (float)voo.y(), z = (float)voo.z();
        // Referência fixa: acompanhar a posição sem girar a visão ao mudar de trajetória.
        float fx = 0, fz = 1;
        ancoraCamera.set(x, y + .8f, z);
        alvoCamera.set(x + fx * 3, y + .4f, z + fz * 3);
        float distancia = 18;
        posicaoCamera.set(x - distancia * fx, y + 12, z - distancia * fz);
        if (panoramica) {
            posicaoCamera.set(x + 17, y + 27, z - 29);
            alvoCamera.set(x, y, z + 6);
        }
        if (introducao < 1) {
            float t = MathUtils.clamp(introducao, 0, 1);
            t = t * t * (3 - 2 * t);
            float angulo = MathUtils.lerp(47, 161.4f, t) + (float)voo.rumo();
            float raio = MathUtils.lerp(16, 13.2f, t);
            posicaoCamera.set(x + MathUtils.sinDeg(angulo) * raio, y + MathUtils.lerp(7.7f, 5.7f, t),
                    z + MathUtils.cosDeg(angulo) * raio);
            alvoCamera.set(x, y + .5f, z);
        }
        if (estado == Estado.VITORIA) {
            tempoFinal += delta;
            float angulo = 155 + Math.min(tempoFinal, 9) * 3;
            posicaoCamera.set(x + MathUtils.sinDeg(angulo) * 16, y + 7, z + MathUtils.cosDeg(angulo) * 16);
            alvoCamera.set(x, y + .3f, z + 1);
        } else tempoFinal = 0;
        // No túnel, preferir uma tomada baixa antes de comprimir a distância até a cabine.
        for (var arco : missao.travessias()) {
            if (Math.abs(x - arco.x()) < arco.meiaAbertura() - 1.5
                    && Math.abs(z - arco.z()) < arco.profundidade() * .5 + 17
                    && y < arco.alturaLivre() - 2) {
                posicaoCamera.y = Math.min(posicaoCamera.y, (float)arco.alturaLivre() - 1.2f);
            }
        }
        evitarObstaculos(missao, posicaoCamera);
        // A translação segue a nave no mesmo quadro; só a órbita e o foco relativo são suavizados.
        posicaoCamera.sub(x,y,z);
        alvoCamera.sub(x,y,z);
        if (!cameraInicializada) {
            deslocamentoCamera.set(posicaoCamera); focoSuave.set(alvoCamera);
        } else {
            deslocamentoCamera.lerp(posicaoCamera, suave(7, delta));
            focoSuave.lerp(alvoCamera, suave(7, delta));
        }
        candidatoCamera.set(deslocamentoCamera).add(x,y,z);
        evitarObstaculos(missao, candidatoCamera);
        camera.position.set(candidatoCamera);
        cameraInicializada = true;
        camera.up.set(Vector3.Y); camera.lookAt(x+focoSuave.x,y+focoSuave.y,z+focoSuave.z); camera.update();
    }

    /** Rumo real da visão, inclusive durante órbita, transição e desvio de obstáculos. */
    public double rumoDaCamera() { return Math.toDegrees(Math.atan2(camera.direction.x,camera.direction.z)); }

    private void evitarObstaculos(MissaoResgate3D missao, Vector3 destino) {
        float t = 1;
        for (var rocha : missao.rochas()) {
            t = Math.min(t, GeometriaCameraResgate.fracaoCilindro(ancoraCamera.x, ancoraCamera.y, ancoraCamera.z,
                    destino.x, destino.y, destino.z, (float)rocha.x(), (float)rocha.z(),
                    (float)rocha.raio() + .8f, (float)rocha.altura() + .8f));
        }
        for (var arco : missao.travessias()) {
            float esquerda = (float)(arco.x() - arco.meiaLargura()), direita = (float)(arco.x() + arco.meiaLargura());
            float vazioEsquerdo = (float)(arco.x() - arco.meiaAbertura()), vazioDireito = (float)(arco.x() + arco.meiaAbertura());
            float frente = (float)(arco.z() - arco.profundidade() * .5), fundo = (float)(arco.z() + arco.profundidade() * .5);
            t = Math.min(t, caixaCamera(destino, esquerda, (float)arco.alturaLivre(), frente, direita, (float)arco.altura(), fundo));
            t = Math.min(t, caixaCamera(destino, esquerda, 0, frente, vazioEsquerdo, (float)arco.alturaLivre(), fundo));
            t = Math.min(t, caixaCamera(destino, vazioDireito, 0, frente, direita, (float)arco.alturaLivre(), fundo));
        }
        if (t < 1) destino.lerp(ancoraCamera, 1 - Math.max(0, t - .035f));
        destino.y = Math.max(.5f, destino.y);
    }

    private float caixaCamera(Vector3 destino, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        return GeometriaCameraResgate.fracaoCaixa(ancoraCamera.x, ancoraCamera.y, ancoraCamera.z,
                destino.x, destino.y, destino.z, minX - .6f, minY - .6f, minZ - .6f,
                maxX + .6f, maxY + .6f, maxZ + .6f);
    }

    /** Coordenadas normalizadas, origem inferior esquerda. Z negativo indica ponto atrás da câmera. */
    public Vector3 projetar(float x, float y, float z) {
        Vector3 ponto = new Vector3(x, y, z);
        float frente = (x - camera.position.x) * camera.direction.x
                + (y - camera.position.y) * camera.direction.y + (z - camera.position.z) * camera.direction.z;
        camera.project(ponto, 0, 0, 1, 1);
        ponto.z = frente <= 0 ? -1 : MathUtils.clamp(ponto.z, 0, 1);
        return ponto;
    }

    private void atualizarPorta(float delta, boolean pousada, boolean embarcando) {
        portaDaNave.atualizar(delta, pousada, embarcando);
        if (nave.animationController.current == null) {
            if (nave.modelInstance.getAnimation("abrir_porta") == null) return;
            nave.animationController.setAnimation("abrir_porta", -1).speed = 0;
        }
        // Amostrar o clip no progresso da porta original; não deixar um segundo relógio competir.
        nave.animationController.current.time = Math.min(.9999f, portaDaNave.abertura())
                * nave.animationController.current.duration;
    }

    private static void visivel(Node no, boolean visivel) {
        if (no == null) return;
        for (NodePart parte : no.parts) parte.enabled = visivel;
    }

    private static void visivelRecursivo(Node no, boolean visivel) {
        visivel(no, visivel);
        for (Node filho : no.getChildren()) visivelRecursivo(filho, visivel);
    }

    private static final class Tripulante {
        final Scene cena;
        final Vector3 posicao = new Vector3(), inicio = new Vector3();
        final Vector3[] caminho = {new Vector3(), new Vector3(), new Vector3(), new Vector3(), new Vector3()};
        Situacao situacao;
        boolean presente = true, inicializado;
        float rumo;
        String animacao;
        Tripulante(Scene cena) { this.cena = cena; }
    }

    private void animar(Tripulante npc, String nome) {
        if (nome.equals(npc.animacao)) return;
        if (npc.cena.modelInstance.getAnimation(nome) == null) nome = "parado";
        npc.cena.animationController.animate(nome, -1, null, .2f);
        npc.animacao = nome;
    }

    private void atualizarPassageiro(Tripulante npc, Pouso plataforma, Passageiro p, Nave voo,
                                    float fx, float fz, float delta) {
        if (p.situacao() == Situacao.A_BORDO) {
            if (npc.presente) { cenas.removeScene(npc.cena); npc.presente = false; }
            npc.situacao = p.situacao(); return;
        }
        if (!npc.presente) { cenas.addScene(npc.cena); npc.presente = true; }
        if (p.situacao() == Situacao.ENTREGUE) {
            Pouso base = locais.get("base");
            int indice = p.id().equals("maria") ? 0 : p.id().equals("rosa") ? 1 : 2;
            // Área segura junto ao perímetro do deque, fora dos pés e da rampa.
            npc.posicao.set((float)base.x() - 5.2f + indice * 1.55f, (float)base.y() + .04f, (float)base.z() + 4.1f);
            npc.rumo = 180;
            animar(npc, "parado");
        } else {
            float esperaX = (float)plataforma.x() + 3.9f, esperaY = (float)plataforma.y() + .04f;
            float esperaZ = (float)plataforma.z() - 2;
            if (!npc.inicializado) {
                npc.posicao.set(esperaX, esperaY, esperaZ); npc.rumo = -105; npc.inicializado = true;
            }
            boolean embarcando = p.situacao() == Situacao.EMBARCANDO;
            if (embarcando) {
                if (npc.situacao != Situacao.EMBARCANDO) prepararCaminho(npc, voo, fx, fz, esperaY);
                Vector3 antiga = npc.inicio.set(npc.posicao);
                seguirCaminho(npc, PortaDaNave.progressoDaEntrada((float)p.progresso()));
                float dx = npc.posicao.x - antiga.x, dz = npc.posicao.z - antiga.z;
                if (dx * dx + dz * dz > .00001f) npc.rumo = MathUtils.lerpAngleDeg(npc.rumo,
                        MathUtils.atan2Deg(dx, dz), suave(14, delta));
                animar(npc, p.progresso() < .25 ? "parado" : "andar");
            } else {
                float dx = esperaX - npc.posicao.x, dz = esperaZ - npc.posicao.z;
                float distancia = (float)Math.hypot(dx, dz);
                if (distancia > .04f) {
                    float passo = Math.min(distancia, delta * 2.5f);
                    npc.posicao.add(dx / distancia * passo, 0, dz / distancia * passo);
                    npc.posicao.y = MathUtils.lerp(npc.posicao.y, esperaY, suave(8, delta));
                    npc.rumo = MathUtils.lerpAngleDeg(npc.rumo, MathUtils.atan2Deg(dx, dz), suave(12, delta));
                    animar(npc, "andar");
                } else {
                    npc.posicao.set(esperaX, esperaY, esperaZ);
                    float navDx = (float)voo.x() - esperaX, navDz = (float)voo.z() - esperaZ;
                    boolean perto = navDx * navDx + navDz * navDz < 28 * 28 && voo.y() < esperaY + 15;
                    if (perto) npc.rumo = MathUtils.lerpAngleDeg(npc.rumo, MathUtils.atan2Deg(navDx, navDz), suave(3, delta));
                    animar(npc, "parado");
                }
            }
        }
        npc.situacao = p.situacao();
        npc.cena.modelInstance.transform.setToTranslation(npc.posicao).rotate(Vector3.Y, npc.rumo);
    }

    private void prepararCaminho(Tripulante npc, Nave voo, float fx, float fz, float solo) {
        float x = (float)voo.x(), z = (float)voo.z();
        float lateral = (npc.posicao.x - x) * fz - (npc.posicao.z - z) * fx;
        float lado = lateral < 0 ? -1 : 1;
        float afastamento = Math.max(3.6f, Math.abs(lateral));
        float frente = (npc.posicao.x - x) * fx + (npc.posicao.z - z) * fz;
        npc.caminho[0].set(npc.posicao);
        npc.caminho[1].set(x + lado * afastamento * fz + frente * fx, solo,
                z - lado * afastamento * fx + frente * fz);
        npc.caminho[2].set(x + lado * 3.6f * fz - 3.6f * fx, solo, z - lado * 3.6f * fx - 3.6f * fz);
        npc.caminho[3].set(x - 3.0f * fx, solo, z - 3.0f * fz);
        npc.caminho[4].set(x - .95f * fx, solo + .30f, z - .95f * fz);
    }

    private void seguirCaminho(Tripulante npc, float progresso) {
        float distancia = 0;
        for (int i = 0; i < 4; i++) distancia += npc.caminho[i].dst(npc.caminho[i + 1]);
        float restante = MathUtils.clamp(progresso, 0, 1) * distancia;
        for (int i = 0; i < 4; i++) {
            float trecho = npc.caminho[i].dst(npc.caminho[i + 1]);
            if (restante <= trecho || i == 3) {
                npc.posicao.set(npc.caminho[i]).lerp(npc.caminho[i + 1], trecho < .001f ? 1 : MathUtils.clamp(restante / trecho, 0, 1));
                return;
            }
            restante -= trecho;
        }
    }

    public void desenhar() {
        if (!pronto) return;
        GL20 gl = Gdx.gl;
        gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        gl.glEnable(GL20.GL_DEPTH_TEST);
        gl.glDepthMask(true);
        gl.glClearColor(ceuAtual.r, ceuAtual.g, ceuAtual.b, 1);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        efeitos.desenharCeu(intensidadePoeira);
        cenas.render();
        efeitos.desenharParticulas();
    }

    public void resize(int largura, int altura) {
        camera.viewportWidth = Math.max(1, largura);
        camera.viewportHeight = Math.max(1, altura);
        double proporcao = camera.viewportWidth / camera.viewportHeight;
        camera.fieldOfView = (float)Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(29)) * Math.max(1, (4.0/3) / proporcao)));
        camera.update();
    }

    @Override public void dispose() {
        if (efeitos != null) efeitos.dispose();
        if (cenas != null) cenas.dispose();
        if (sol != null) sol.dispose();
        assets.dispose();
    }
}
