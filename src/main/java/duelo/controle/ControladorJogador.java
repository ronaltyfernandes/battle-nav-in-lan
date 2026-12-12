package duelo.controle;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.modelo.Nave;
import duelo.nucleo.GerenciadorEntrada;
import duelo.nucleo.Mundo;
import duelo.util.MatematicaUtil;
import javafx.scene.input.KeyCode;

public class ControladorJogador implements ControladorNave {

    private static final double VELOCIDADE_MIRA_TECLADO = Math.toRadians(140); // rad/s com Q/E

    private final GerenciadorEntrada entrada = GerenciadorEntrada.obterInstancia();
    private boolean miraPorMouse = true;
    private double deslocamentoMiraTeclado;

    @Override
    public void atualizar(Nave nave, Mundo mundo, double deltaTempo) {
        // Movimento
        double dx = 0;
        double dy = 0;
        if (entrada.estaPressionada(KeyCode.A, KeyCode.LEFT)) dx -= 1;
        if (entrada.estaPressionada(KeyCode.D, KeyCode.RIGHT)) dx += 1;
        if (entrada.estaPressionada(KeyCode.W, KeyCode.UP)) dy -= 1;
        if (entrada.estaPressionada(KeyCode.S, KeyCode.DOWN)) dy += 1;
        nave.definirMovimento(dx, dy);

        // Mira: mouse, ou Q/E para girar pelo teclado
        boolean esquerda = entrada.estaPressionada(KeyCode.Q);
        boolean direita = entrada.estaPressionada(KeyCode.E);
        if (esquerda || direita) {
            if (miraPorMouse) {
                deslocamentoMiraTeclado = MatematicaUtil.normalizarAngulo(
                        nave.getAnguloMira() - nave.getLado().getAnguloFrontal());
                miraPorMouse = false;
            }
            double direcao = (direita ? 1 : 0) - (esquerda ? 1 : 0);
            double maximo = Math.toRadians(ConfiguracaoJogo.ANGULO_MAXIMO_MIRA_GRAUS);
            deslocamentoMiraTeclado = MatematicaUtil.limitar(
                    deslocamentoMiraTeclado + direcao * VELOCIDADE_MIRA_TECLADO * deltaTempo, -maximo, maximo);
        }
        if (entrada.consumirMovimentoMouse()) {
            miraPorMouse = true;
        }
        if (miraPorMouse && entrada.possuiMouse()) {
            nave.mirarEm(entrada.getMouseX(), entrada.getMouseY());
        } else {
            nave.definirAnguloMira(nave.getLado().getAnguloFrontal() + deslocamentoMiraTeclado);
        }

        // Gatilho (toque = normal, segurar = carregado)
        nave.definirGatilhoPressionado(entrada.disparoPressionado());
        nave.definirHabilidadePressionada(entrada.habilidadePressionada());
    }
}
