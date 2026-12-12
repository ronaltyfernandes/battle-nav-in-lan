package duelo.modelo;

import duelo.configuracao.ConfiguracaoJogo;

/**
 * Metade da arena a que pertence uma nave ou projétil:
 * jogador na metade inferior mirando para cima, inimigo na superior mirando para baixo.
 */
public enum Lado {
    JOGADOR(-Math.PI / 2),
    INIMIGO(Math.PI / 2);

    private static final double MARGEM_LINHA = 6;

    private final double anguloFrontal;

    Lado(double anguloFrontal) {
        this.anguloFrontal = anguloFrontal;
    }

    /** Direção frontal rumo ao adversário, em radianos. */
    public double getAnguloFrontal() {
        return anguloFrontal;
    }

    public Lado adversario() {
        return this == JOGADOR ? INIMIGO : JOGADOR;
    }

    /** Menor Y permitido para o centro de uma nave deste lado. */
    public double yMinimo(double raio) {
        return this == JOGADOR ? ConfiguracaoJogo.Y_LINHA_CENTRAL + raio + MARGEM_LINHA : raio + MARGEM_LINHA;
    }

    /** Maior Y permitido para o centro de uma nave deste lado. */
    public double yMaximo(double raio) {
        return this == JOGADOR ? ConfiguracaoJogo.ALTURA_ARENA - raio - MARGEM_LINHA
                               : ConfiguracaoJogo.Y_LINHA_CENTRAL - raio - MARGEM_LINHA;
    }
}
