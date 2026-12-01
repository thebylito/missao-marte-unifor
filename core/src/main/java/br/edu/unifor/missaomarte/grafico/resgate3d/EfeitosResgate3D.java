package br.edu.unifor.missaomarte.grafico.resgate3d;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.decals.CameraGroupStrategy;
import com.badlogic.gdx.graphics.g3d.decals.Decal;
import com.badlogic.gdx.graphics.g3d.decals.DecalBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/** Atmosfera e partículas locais. Recursos pequenos, reutilizados e independentes dos GLBs. */
final class EfeitosResgate3D implements Disposable {
    private final PerspectiveCamera camera;
    private final Texture ceu, fumaca, mira;
    // Retidos para recarregar as texturas se o Android recriar o contexto GL.
    private final Pixmap pixelsCeu, pixelsFumaca, pixelsMira;
    private final Decal indicadorPouso;
    private boolean mostrarIndicador;
    private final SpriteBatch fundo = new SpriteBatch();
    private final Matrix4 ortho = new Matrix4();
    private final CameraGroupStrategy grupos;
    private final DecalBatch particulas;
    private final Particula[] pool = new Particula[148];
    private final Particula[] explosao = new Particula[88];
    private final RandomXS128 random = new RandomXS128(713);
    private final Vector3 sol = new Vector3();
    private float emissaoPoeira, emissaoVento;

    EfeitosResgate3D(PerspectiveCamera camera) {
        this.camera = camera;
        Pixmap gradiente = new Pixmap(2, 128, Pixmap.Format.RGBA8888);
        Color baixa = new Color(.78f, .48f, .31f, 1), alta = new Color(.25f, .32f, .45f, 1);
        Color cor = new Color();
        for (int y = 0; y < 128; y++) {
            cor.set(alta).lerp(baixa, (float)Math.pow(y / 127f, .6));
            gradiente.setColor(cor); gradiente.drawLine(0, y, 1, y);
        }
        pixelsCeu = gradiente;
        ceu = new Texture(new PixmapTextureData(pixelsCeu, null, false, false, true));
        ceu.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        Pixmap radial = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            float dx = (x - 31.5f) / 31.5f, dy = (y - 31.5f) / 31.5f;
            float a = Math.max(0, 1 - dx * dx - dy * dy);
            radial.setColor(1, 1, 1, a * a); radial.drawPixel(x, y);
        }
        pixelsFumaca = radial;
        fumaca = new Texture(new PixmapTextureData(pixelsFumaca, null, false, false, true));
        fumaca.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        // Contorno escuro para manter a leitura tanto na areia quanto nos deques claros.
        pixelsMira = new Pixmap(256, 256, Pixmap.Format.RGBA8888);
        pixelsMira.setBlending(Pixmap.Blending.None);
        for (int py = 0; py < 256; py++) for (int px = 0; px < 256; px++) {
            float dx = Math.abs(px - 127.5f), dy = Math.abs(py - 127.5f);
            float anel = Math.abs((float)Math.hypot(dx, dy) - 107) - 2.5f;
            float cruz = Math.min(Math.max(dx - 26, dy - 1.5f), Math.max(dx - 1.5f, dy - 26));
            float marcas = Math.min(Math.max(Math.abs(dx - 115) - 8, dy - 2),
                    Math.max(dx - 2, Math.abs(dy - 115) - 8));
            float distancia = Math.min(anel, Math.min(cruz, marcas));
            float tinta = MathUtils.clamp(.5f - distancia, 0, 1);
            float alpha = Math.max(tinta, .85f * MathUtils.clamp(3 - distancia, 0, 1));
            pixelsMira.setColor(MathUtils.lerp(.015f, .25f, tinta), MathUtils.lerp(.07f, 1, tinta),
                    MathUtils.lerp(.09f, .95f, tinta), alpha);
            pixelsMira.drawPixel(px, py);
        }
        mira = new Texture(new PixmapTextureData(pixelsMira, null, false, false, true));
        mira.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        indicadorPouso = Decal.newDecal(8, 8, new TextureRegion(mira), true);
        // Plano XZ, independente da inclinação da nave e da orientação da câmera.
        indicadorPouso.rotateX(-90);
        TextureRegion regiao = new TextureRegion(fumaca);
        for (int i = 0; i < pool.length; i++) pool[i] = new Particula(regiao);
        for (int i = 0; i < explosao.length; i++) explosao[i] = new Particula(regiao);
        grupos = new CameraGroupStrategy(camera);
        particulas = new DecalBatch(256, grupos);
    }

    void indicarPouso(float x, float z, float solo, boolean visivel) {
        indicadorPouso.setPosition(x, solo + .09f, z);
        mostrarIndicador = visivel;
    }

    void atualizar(float delta, float x, float y, float z, float solo, float potencia, float tempestade) {
        for (Particula p : pool) if (p.vida > 0) {
            p.vida -= delta;
            p.x += p.vx * delta; p.y += p.vy * delta; p.z += p.vz * delta;
        }
        for (Particula p : explosao) if (p.vida > 0) {
            p.vida -= delta;
            p.x += p.vx * delta; p.y += p.vy * delta; p.z += p.vz * delta;
            float arrasto = Math.max(0, 1 - delta * (p.tipo == 2 ? 1.4f : .75f));
            p.vx *= arrasto; p.vz *= arrasto;
            p.vy += (p.tipo == 2 ? -7.5f : .6f) * delta;
            if (p.y < p.piso) { p.y = p.piso; p.vy = Math.abs(p.vy) * .22f; }
        }
        float proximidade = MathUtils.clamp(1 - (y - solo - 1.1f) / 8, 0, 1);
        emissaoPoeira += delta * 48 * proximidade * potencia;
        while (emissaoPoeira >= 1) {
            emissaoPoeira--;
            Particula p = livre(); if (p == null) break;
            float a = random.nextFloat() * MathUtils.PI2;
            float r = .7f + random.nextFloat() * 1.1f;
            p.x = x + MathUtils.cos(a) * r; p.z = z + MathUtils.sin(a) * r;
            p.y = solo + .12f;
            float velocidade = 2.5f + potencia * 3.2f;
            p.vx = MathUtils.cos(a) * velocidade; p.vz = MathUtils.sin(a) * velocidade;
            p.vy = .35f + random.nextFloat() * .5f;
            p.total = p.vida = .9f + random.nextFloat() * .7f;
            p.tamanho = .9f + random.nextFloat() * 1.1f; p.vento = false;
        }
        emissaoVento += delta * tempestade * 24;
        while (emissaoVento >= 1) {
            emissaoVento--;
            Particula p = livre(); if (p == null) break;
            p.x = x - 14 + random.nextFloat() * 25;
            p.z = z - 14 + random.nextFloat() * 30;
            p.y = Math.max(solo + .4f, y - 3 + random.nextFloat() * 10);
            p.vx = 12 + random.nextFloat() * 5; p.vy = -.12f; p.vz = 3;
            p.total = p.vida = 1.1f + random.nextFloat() * .6f;
            p.tamanho = .8f + random.nextFloat(); p.vento = true;
        }
    }

    /** Disparo finito: não depende da disponibilidade de partículas da tempestade. */
    void explodir(float x, float y, float z, float solo) {
        for (int i = 0; i < explosao.length; i++) {
            Particula p = explosao[i];
            p.tipo = i < 24 ? 1 : i < 60 ? 2 : 3; // chama, faísca, fumaça
            float angulo = random.nextFloat() * MathUtils.PI2;
            float velocidade = p.tipo == 2 ? 3 + random.nextFloat() * 4 : .6f + random.nextFloat() * 1.5f;
            p.x = x + (random.nextFloat() - .5f) * 1.8f;
            p.y = y + .3f + random.nextFloat() * 1.6f;
            p.z = z + (random.nextFloat() - .5f) * 1.8f;
            p.piso = solo + .1f;
            p.vx = MathUtils.cos(angulo) * velocidade;
            p.vz = MathUtils.sin(angulo) * velocidade;
            p.vy = p.tipo == 2 ? 2 + random.nextFloat() * 4 : .5f + random.nextFloat() * 1.5f;
            p.total = p.vida = p.tipo == 1 ? .45f + random.nextFloat() * .6f
                    : p.tipo == 2 ? .7f + random.nextFloat() * .9f : 1.8f + random.nextFloat() * .9f;
            p.tamanho = p.tipo == 1 ? .65f + random.nextFloat() * .85f
                    : p.tipo == 2 ? .05f + random.nextFloat() * .07f : .8f + random.nextFloat() * .7f;
            p.decal.setBlending(GL20.GL_SRC_ALPHA, p.tipo == 3 ? GL20.GL_ONE_MINUS_SRC_ALPHA : GL20.GL_ONE);
        }
    }

    private Particula livre() {
        for (Particula p : pool) if (p.vida <= 0) return p;
        return null;
    }

    void desenharCeu(float poeira) {
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST); Gdx.gl.glDepthMask(false);
        fundo.setProjectionMatrix(ortho.setToOrtho2D(0, 0, w, h));
        fundo.begin(); fundo.setColor(1, 1 - poeira * .08f, 1 - poeira * .15f, 1);
        fundo.draw(ceu, 0, 0, w, h);
        sol.set(camera.position).add(115, 54, 160);
        float frente = (sol.x - camera.position.x) * camera.direction.x
                + (sol.y - camera.position.y) * camera.direction.y
                + (sol.z - camera.position.z) * camera.direction.z;
        if (frente > 0) {
            camera.project(sol);
            float raio = h * .04f;
            fundo.setColor(1, .68f, .35f, .38f * (1 - poeira));
            fundo.draw(fumaca, sol.x - raio * 4, sol.y - raio * 4, raio * 8, raio * 8);
            fundo.setColor(1, .84f, .61f, 1 - poeira * .95f);
            fundo.draw(fumaca, sol.x - raio, sol.y - raio, raio * 2, raio * 2);
        }
        fundo.setColor(Color.WHITE); fundo.end();
        Gdx.gl.glDepthMask(true); Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    void desenharParticulas() {
        // Preserve the scene depth: smoke and wind disappear behind rocks and the hull.
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST); Gdx.gl.glDepthMask(false);
        if (mostrarIndicador) particulas.add(indicadorPouso);
        for (Particula p : pool) if (p.vida > 0) {
            float idade = 1 - p.vida / p.total;
            float alpha = MathUtils.sin(idade * MathUtils.PI) * (p.vento ? .20f : .29f);
            p.decal.setPosition(p.x, p.y, p.z);
            p.decal.setDimensions(p.vento ? p.tamanho * 2.2f : p.tamanho * (1 + idade * 2.2f),
                    p.vento ? .075f : p.tamanho * (.55f + idade));
            p.decal.lookAt(camera.position, camera.up);
            if (p.vento) p.decal.rotateZ(-12);
            p.decal.setColor(p.vento ? .86f : .66f, p.vento ? .64f : .39f, p.vento ? .42f : .23f, alpha);
            particulas.add(p.decal);
        }
        for (Particula p : explosao) if (p.vida > 0) {
            float idade = 1 - p.vida / p.total;
            p.decal.setPosition(p.x, p.y, p.z);
            p.decal.lookAt(camera.position, camera.up);
            if (p.tipo == 1) {
                float tamanho = p.tamanho * (1 + idade * 1.2f);
                p.decal.setDimensions(tamanho, tamanho);
                p.decal.setColor(1, .72f - idade * .5f, .12f * (1 - idade), (1 - idade) * .9f);
            } else if (p.tipo == 2) {
                p.decal.setDimensions(p.tamanho, p.tamanho * 3.6f);
                p.decal.rotateZ(p.vx * 9);
                p.decal.setColor(1, .76f, .26f, 1 - idade);
            } else {
                float tamanho = p.tamanho * (1 + idade * 2.4f);
                p.decal.setDimensions(tamanho, tamanho);
                float cor = .19f + idade * .15f;
                p.decal.setColor(cor + .12f, cor + .03f, cor, MathUtils.sin(idade * MathUtils.PI) * .53f);
            }
            particulas.add(p.decal);
        }
        particulas.flush(); Gdx.gl.glDepthMask(true);
    }

    private static final class Particula {
        final Decal decal;
        float x, y, z, vx, vy, vz, vida, total, tamanho, piso;
        int tipo;
        boolean vento;
        Particula(TextureRegion regiao) { decal = Decal.newDecal(regiao, true); }
    }

    @Override public void dispose() {
        particulas.dispose(); grupos.dispose(); fundo.dispose(); ceu.dispose(); fumaca.dispose(); mira.dispose();
        pixelsCeu.dispose(); pixelsFumaca.dispose(); pixelsMira.dispose();
    }
}
