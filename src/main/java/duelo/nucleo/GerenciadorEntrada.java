package duelo.nucleo;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Window;

import java.util.EnumSet;
import java.util.Set;

/** Mantém o estado atual de teclado e mouse para consulta pelos controladores. */
public final class GerenciadorEntrada {

    private static GerenciadorEntrada instancia;

    /** Teclas que o jogo "segura" para não acionarem botões da interface. */
    private static final Set<KeyCode> TECLAS_JOGO = EnumSet.of(
            KeyCode.W, KeyCode.A, KeyCode.S, KeyCode.D,
            KeyCode.UP, KeyCode.DOWN, KeyCode.LEFT, KeyCode.RIGHT,
            KeyCode.SPACE, KeyCode.Q, KeyCode.E, KeyCode.SHIFT);

    private final Set<KeyCode> teclasPressionadas = EnumSet.noneOf(KeyCode.class);
    private final Set<KeyCode> teclasRecemPressionadas = EnumSet.noneOf(KeyCode.class);
    private double mouseX;
    private double mouseY;
    private boolean possuiMouse;
    private boolean mouseMoveu;
    private boolean disparoMousePressionado;
    private boolean habilidadeMousePressionada;
    private boolean capturarTeclasJogo;

    private GerenciadorEntrada() {
    }

    public static synchronized GerenciadorEntrada obterInstancia() {
        if (instancia == null) {
            instancia = new GerenciadorEntrada();
        }
        return instancia;
    }

    /** Liga o gerenciador à cena (uma vez só). */
    public void vincular(Scene cena) {
        cena.addEventFilter(KeyEvent.KEY_PRESSED, evento -> {
            if (teclasPressionadas.add(evento.getCode())) {
                teclasRecemPressionadas.add(evento.getCode());
            }
            if (capturarTeclasJogo && TECLAS_JOGO.contains(evento.getCode())) {
                evento.consume();
            }
        });
        cena.addEventFilter(KeyEvent.KEY_RELEASED, evento -> {
            teclasPressionadas.remove(evento.getCode());
            if (capturarTeclasJogo && TECLAS_JOGO.contains(evento.getCode())) {
                evento.consume();
            }
        });
        if (cena.getWindow() != null) {
            observarFoco(cena.getWindow());
        }
        cena.windowProperty().addListener((observavel, anterior, janela) -> {
            if (janela != null) {
                observarFoco(janela);
            }
        });
    }

    /** Se a janela perde o foco, solta tudo (evita tecla "presa"). */
    private void observarFoco(Window janela) {
        janela.focusedProperty().addListener((observavel, estavaFocada, focada) -> {
            if (!focada) {
                teclasPressionadas.clear();
                disparoMousePressionado = false;
                habilidadeMousePressionada = false;
            }
        });
    }

    public boolean estaPressionada(KeyCode... teclas) {
        for (KeyCode tecla : teclas) {
            if (teclasPressionadas.contains(tecla)) {
                return true;
            }
        }
        return false;
    }

    /** true uma única vez por toque na tecla. */
    public boolean consumirToque(KeyCode tecla) {
        return teclasRecemPressionadas.remove(tecla);
    }

    /** Gatilho: botão esquerdo do mouse ou Espaço. */
    public boolean disparoPressionado() {
        return disparoMousePressionado || teclasPressionadas.contains(KeyCode.SPACE);
    }

    /** Poder especial da classe: SHIFT ou botão direito do mouse. */
    public boolean habilidadePressionada() {
        return habilidadeMousePressionada || teclasPressionadas.contains(KeyCode.SHIFT);
    }

    public void definirHabilidadeMousePressionada(boolean pressionada) {
        habilidadeMousePressionada = pressionada;
    }

    /** Posição do mouse já em coordenadas da arena. */
    public void definirPosicaoMouse(double x, double y) {
        mouseX = x;
        mouseY = y;
        possuiMouse = true;
        mouseMoveu = true;
    }

    public boolean consumirMovimentoMouse() {
        boolean moveu = mouseMoveu;
        mouseMoveu = false;
        return moveu;
    }

    public void definirDisparoMousePressionado(boolean pressionado) {
        disparoMousePressionado = pressionado;
    }

    /** Solta o gatilho (ex.: Espaço usado para clicar em "Retomar" não vira tiro). */
    public void soltarDisparo() {
        teclasPressionadas.remove(KeyCode.SPACE);
        disparoMousePressionado = false;
    }

    public void definirCapturaTeclasJogo(boolean capturar) {
        capturarTeclasJogo = capturar;
    }

    public void limpar() {
        teclasPressionadas.clear();
        teclasRecemPressionadas.clear();
        disparoMousePressionado = false;
        habilidadeMousePressionada = false;
        mouseMoveu = false;
    }

    public double getMouseX() { return mouseX; }
    public double getMouseY() { return mouseY; }
    public boolean possuiMouse() { return possuiMouse; }
}
