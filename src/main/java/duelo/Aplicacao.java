package duelo;

import duelo.audio.GerenciadorAudio;
import duelo.nucleo.MotorJogo;
import duelo.rede.SessaoLan;
import duelo.visao.GerenciadorTelas;
import javafx.application.Application;
import javafx.stage.Stage;

public class Aplicacao extends Application {

    @Override
    public void start(Stage palco) {
        com.esotericsoftware.minlog.Log.set(com.esotericsoftware.minlog.Log.LEVEL_TRACE);
        palco.setTitle("Duelo Oculto - Operação Aérea");
        GerenciadorTelas gerenciadorTelas = GerenciadorTelas.obterInstancia();
        gerenciadorTelas.inicializar(palco);
        gerenciadorTelas.mostrarMenu();
        palco.show();
    }

    @Override
    public void stop() {
        SessaoLan.encerrarAtual("Aplicação encerrada.");
        GerenciadorTelas.obterInstancia().encerrarTudo();
        MotorJogo.obterInstancia().parar();
        GerenciadorAudio.obterInstancia().encerrar();
    }

    public static void main(String[] argumentos) {
        launch(argumentos);
    }
}
