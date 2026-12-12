package duelo.modelo;

import duelo.configuracao.ConfiguracaoJogo;

/**
 * Classe tática da nave. Cada classe possui um poder especial único
 * (acionado com SHIFT ou botão direito do mouse, com tempo de recarga).
 */

//TODO colocar outra classe
public enum ClasseNave {

    INTERCEPTORA("INTERCEPTORA", "FLARES",
            String.format("Cortina de flares: absorve até %d de vida dos projéteis hostis que já cruzaram a fronteira, num raio de %.0f.",
                    ConfiguracaoJogo.FLARES_ABSORCAO, ConfiguracaoJogo.FLARES_RAIO)),

    ASSALTO("ASSALTO", "CLUSTER",
            String.format("Disparo cluster: projétil de %d de vida que se divide em %d balas em leque ao cruzar a fronteira ou ao colidir.",
                    ConfiguracaoJogo.CLUSTER_VIDA, ConfiguracaoJogo.CLUSTER_FRAGMENTOS));

    private final String rotulo;
    private final String habilidade;
    private final String descricao;

    ClasseNave(String rotulo, String habilidade, String descricao) {
        this.rotulo = rotulo;
        this.habilidade = habilidade;
        this.descricao = descricao;
    }

    public String getRotulo() { return rotulo; }
    public String getHabilidade() { return habilidade; }
    public String getDescricao() { return descricao; }
}
