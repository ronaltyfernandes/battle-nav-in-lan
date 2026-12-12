package duelo.modelo;

import duelo.configuracao.ConfiguracaoJogo;

/** Categorias de disparo emitidas pelas aeronaves. */
public enum TipoDisparo {

    NORMAL(ConfiguracaoJogo.CUSTO_NORMAL, ConfiguracaoJogo.VELOCIDADE_NORMAL),
    CARREGADO(ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO, ConfiguracaoJogo.VELOCIDADE_CARREGADO),
    CLUSTER(0, ConfiguracaoJogo.VELOCIDADE_CLUSTER);

    private final double custoEnergiaMinimo;
    private final double velocidade;

    TipoDisparo(double custoEnergiaMinimo, double velocidade) {
        this.custoEnergiaMinimo = custoEnergiaMinimo;
        this.velocidade = velocidade;
    }

    public double getCustoEnergia() {
        return custoEnergiaMinimo;
    }

    public double getVelocidade() {
        return velocidade;
    }
}
