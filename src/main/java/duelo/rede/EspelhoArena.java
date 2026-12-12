package duelo.rede;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.modelo.Lado;
import duelo.util.MatematicaUtil;

/** Espelhamos tudo para que na outra tela seja reaproveitado o restante da aplicação quando em lan e que o
 * usuario sempre fique na parte inferior e o inimigo na superior */

public final class EspelhoArena {
    private EspelhoArena() {}

    public static double espelharY(double y) {
        return ConfiguracaoJogo.ALTURA_ARENA - y;
    }
    public static double espelharDy(double dy) {
        return -dy;
    }
    public static double espelharAngulo(double angulo) {
        return MatematicaUtil.normalizarAngulo(-angulo);
    }
    public static Lado espelharLado(Lado lado) {
        return lado == null ? null : lado.adversario();
    }
}
