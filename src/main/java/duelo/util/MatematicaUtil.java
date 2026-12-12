package duelo.util;

/** Funções matemáticas pequenas usadas que estamos usando em varios lugares. */
public final class MatematicaUtil {

    private MatematicaUtil() {
    }

    public static double limitar(double valor, double minimo, double maximo) {
        return Math.max(minimo, Math.min(maximo, valor));
    }

    /** usei dessa forma pq ficou bem mais facil de visualizar o valor durante o uso */
    public static double normalizarAngulo(double angulo) {
        return Math.IEEEremainder(angulo, Math.PI * 2);
    }

    public static double interpolar(double inicio, double fim, double fator) {
        return inicio + (fim - inicio) * fator;
    }
}
