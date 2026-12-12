package duelo.audio;

/** Efeitos sonoros carregados de /duelo/sons/ com seu volume base (0..1). */
public enum Som {

    TIRO("tiro", 0.55),
    MISSIL("missil", 0.85),
    TIRO_DISTANTE("tiro_distante", 0.40),
    PING_RADAR("ping_radar", 0.45),
    CHOQUE("choque", 0.50),
    IMPACTO_INIMIGO("impacto_inimigo", 0.70),
    IMPACTO_JOGADOR("impacto_jogador", 0.90),
    EXPLOSAO("explosao", 1.00),
    ALERTA_ENERGIA("alerta_energia", 0.45),
    CARGA_2("carga_2", 0.45),
    CARGA_3("carga_3", 0.45),
    CARGA_4("carga_4", 0.48),
    CARGA_5("carga_5", 0.50),
    CARGA_6("carga_6", 0.52),
    CARGA_7("carga_7", 0.55),
    CARGA_8("carga_8", 0.65),
    CLIQUE("clique", 0.50),
    SELECAO("selecao", 0.40),
    PAUSA("pausa", 0.55),
    RETOMAR("retomar", 0.55),
    VITORIA("vitoria", 0.80),
    DERROTA("derrota", 0.80),
    MOTOR("motor_loop", 0.20);

    private static final int NIVEL_CARGA_MINIMO = 2;
    private static final int NIVEL_CARGA_MAXIMO = 8;

    private final String arquivo;
    private final double volume;

    Som(String arquivo, double volume) {
        this.arquivo = arquivo;
        this.volume = volume;
    }

    public String getCaminhoRecurso() {
        return "/duelo/sons/" + arquivo + ".wav";
    }

    public double getVolume() {
        return volume;
    }

    /** Som do "blip" de carga para a potência do míssil (limitada a x2..x8). */
    public static Som carga(int potencia) {
        int nivel = Math.max(NIVEL_CARGA_MINIMO, Math.min(NIVEL_CARGA_MAXIMO, potencia));
        return valueOf("CARGA_" + nivel);
    }
}
