package br.edu.unifor.missaomarte.grafico.resgate3d;

/** Interseções no segmento fechado, sem alocar objetos por obstáculo/quadro. */
final class GeometriaCameraResgate {
    private GeometriaCameraResgate() {}

    static float fracaoCilindro(float ax, float ay, float az, float bx, float by, float bz,
                                float cx, float cz, float raio, float altura) {
        float dx = bx - ax, dz = bz - az, ox = ax - cx, oz = az - cz;
        float a = dx * dx + dz * dz, b = 2 * (dx * ox + dz * oz);
        float c = ox * ox + oz * oz - raio * raio;
        float entrada = 0, saida = 1;
        if (a < .000001f) {
            if (c > 0) return 1;
        } else {
            float d = b * b - 4 * a * c;
            if (d < 0) return 1;
            float raiz = (float)Math.sqrt(d);
            entrada = Math.max(entrada, (-b - raiz) / (2 * a));
            saida = Math.min(saida, (-b + raiz) / (2 * a));
        }
        float dy = by - ay;
        if (Math.abs(dy) < .000001f) {
            if (ay < 0 || ay > altura) return 1;
        } else {
            float t0 = -ay / dy, t1 = (altura - ay) / dy;
            entrada = Math.max(entrada, Math.min(t0, t1));
            saida = Math.min(saida, Math.max(t0, t1));
        }
        return entrada <= saida ? entrada : 1;
    }

    static float fracaoCaixa(float ax, float ay, float az, float bx, float by, float bz,
                            float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        float entrada = 0, saida = 1;
        float d = bx - ax;
        if (Math.abs(d) < .000001f) { if (ax < minX || ax > maxX) return 1; }
        else {
            float a = (minX - ax) / d, b = (maxX - ax) / d;
            entrada = Math.max(entrada, Math.min(a, b)); saida = Math.min(saida, Math.max(a, b));
        }
        d = by - ay;
        if (Math.abs(d) < .000001f) { if (ay < minY || ay > maxY) return 1; }
        else {
            float a = (minY - ay) / d, b = (maxY - ay) / d;
            entrada = Math.max(entrada, Math.min(a, b)); saida = Math.min(saida, Math.max(a, b));
        }
        d = bz - az;
        if (Math.abs(d) < .000001f) { if (az < minZ || az > maxZ) return 1; }
        else {
            float a = (minZ - az) / d, b = (maxZ - az) / d;
            entrada = Math.max(entrada, Math.min(a, b)); saida = Math.min(saida, Math.max(a, b));
        }
        return entrada <= saida ? entrada : 1;
    }
}
