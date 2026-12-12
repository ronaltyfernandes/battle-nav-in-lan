package duelo.configuracao;

/**
 * Constantes de balanceamento. Mude os valores aqui para ajustar o jogo.
 */
public final class ConfiguracaoJogo {

    private ConfiguracaoJogo() {
    }

    // Janela
    public static final double LARGURA_JANELA = 720;
    public static final double ALTURA_JANELA = 680;

    // Arena
    public static final double LARGURA_ARENA = 640;
    public static final double ALTURA_ARENA = 556;
    public static final double Y_LINHA_CENTRAL = ALTURA_ARENA / 2;

    // Nave
    public static final int VIDA_MAXIMA = 8;
    public static final double RAIO_NAVE = 18;
    public static final double VELOCIDADE_NAVE = 250;          // px/s
    public static final double ANGULO_MAXIMO_MIRA_GRAUS = 70;  // abertura da mira para cada lado
    public static final double DISTANCIA_BICO = 26;            // do centro da nave até o bico

    // Energia
    public static final double ENERGIA_MAXIMA = 160;
    /** Segundos sem atirar até a energia começar a voltar. */
    public static final double ATRASO_RECARGA = 0.85;
    /** Energia recuperada por segundo (normal). */
    public static final double TAXA_RECARGA = 22;
    /** Se a energia acabar, a nave trava e só volta a atirar com a barra cheia. */
    public static final double TAXA_RECARGA_ESGOTADA = 28;

    // Disparos
    public static final double TEMPO_CARGA_MAXIMA = 3.2;
    /** Intervalo mínimo entre dois disparos normais. */
    public static final double INTERVALO_DISPARO = 0.15;

    // Bala normal (disparo rápido)
    public static final double CUSTO_NORMAL = 8;
    public static final double RAIO_NORMAL = 5;
    public static final double VELOCIDADE_NORMAL = 598;
    public static final int DANO_NORMAL = 1;
    /** Distância máxima percorrida pela bala normal (60% da extensão da arena). */
    public static final double ALCANCE_MAXIMO_NORMAL = ALTURA_ARENA * 0.60;

    // Míssil carregado (progressivo de 2 até 8 de dano/vida conforme a energia acumulada)
    public static final double CUSTO_CARREGADO_MINIMO = 28;
    public static final double CUSTO_CARREGADO_MAXIMO = ENERGIA_MAXIMA;
    public static final double RAIO_CARREGADO_BASE = 12;       // míssil reduzido a 1 de vida
    public static final double RAIO_CARREGADO_MINIMO = 16;     // míssil nível 2
    public static final double RAIO_CARREGADO_MAXIMO = 36;     // míssil nível 8 (carga máxima)
    public static final double VELOCIDADE_CARREGADO = 713;
    /** Multiplicador da largura da hitbox do m\u00edssil (perpendicular ao voo) em rela\u00e7\u00e3o ao raio. */
    public static final double FATOR_LARGURA_HITBOX_CARREGADO = 1.6;
    public static final int DANO_CARREGADO_MINIMO = 2;
    public static final int DANO_CARREGADO_MAXIMO = VIDA_MAXIMA;

    // Habilidades das classes
    public static final double RECARGA_HABILIDADE = 9;
    /** Interceptora: raio da cortina de flares e vida total de projéteis que ela absorve. */
    public static final double FLARES_RAIO = 150;
    public static final int FLARES_ABSORCAO = 6;
    /** Assalto: vida do projétil cluster, velocidade, raio e número de fragmentos em leque. */
    public static final int CLUSTER_VIDA = 3;
    public static final double VELOCIDADE_CLUSTER = 480;
    public static final double RAIO_CLUSTER = 9;
    public static final int CLUSTER_FRAGMENTOS = 5;
    public static final double CLUSTER_ABERTURA_GRAUS = 40;  // abertura total do leque

    // Partida
    public static final double ATRASO_FIM_PARTIDA = 1.8;
}
