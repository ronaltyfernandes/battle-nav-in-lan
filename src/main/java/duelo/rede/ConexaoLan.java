package duelo.rede;

import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.EndPoint;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import duelo.rede.ProtocoloLan.Desconectar;
import duelo.rede.ProtocoloLan.MensagemLan;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Encapsula o EndPoint do KryoNet (Server no Host ou Client no Cliente) e a conexão
 * TCP ativa da partida, enfileirando mensagens recebidas para o laço do JavaFX e
 * acompanhando o RTT (ping) automático da biblioteca.
 */
public final class ConexaoLan implements AutoCloseable {

    private final EndPoint endPoint;
    private final Connection connection;
    private final ConcurrentLinkedQueue<MensagemLan> recebidas = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean ativa = new AtomicBoolean(true);

    private volatile int pingMs = 1;
    private volatile String motivoFechamento = "Conexão encerrada.";
    private long ultimoPedidoRttNanos;

    public ConexaoLan(Server server, Connection connection) {
        this((EndPoint) server, connection);
    }

    public ConexaoLan(Client client) {
        this((EndPoint) client, client);
    }

    private ConexaoLan(EndPoint endPoint, Connection connection) {
        this.endPoint = endPoint;
        this.connection = connection;

        connection.setKeepAliveTCP(ProtocoloLan.KEEPALIVE_MS);
        connection.setTimeout(ProtocoloLan.TIMEOUT_INATIVIDADE_MS);
        connection.updateReturnTripTime();
        this.ultimoPedidoRttNanos = System.nanoTime();

        endPoint.addListener(new Listener() {
            @Override
            public void received(Connection c, Object objeto) {
                if (c != connection) {
                    return;
                }
                if (objeto instanceof Desconectar desc) {
                    String texto = desc.motivo() == null || desc.motivo().isBlank()
                            ? "O adversário saiu da operação."
                            : desc.motivo();
                    encerrarInterno(texto);
                    return;
                }
                if (objeto instanceof MensagemLan msg) {
                    recebidas.offer(msg);
                }
                atualizarRtt(c);
            }

            @Override
            public void disconnected(Connection c) {
                if (c == connection) {
                    encerrarInterno("Conexão encerrada pelo adversário.");
                }
            }
        });
    }

    private void atualizarRtt(Connection c) {
        int rtt = c.getReturnTripTime();
        if (rtt > 0) {
            pingMs = Math.min(999, rtt);
        }
        long agora = System.nanoTime();
        if (agora - ultimoPedidoRttNanos >= 1_000_000_000L) {
            ultimoPedidoRttNanos = agora;
            c.updateReturnTripTime();
        }
    }

    /** Envia uma mensagem pelo TCP gerenciado pelo KryoNet. */
    public void enviar(MensagemLan mensagem) {
        if (!estaAtiva()) {
            return;
        }
        connection.sendTCP(mensagem);
    }

    /** Retira a próxima mensagem recebida (ou null se a fila estiver vazia). */
    public MensagemLan receberProxima() {
        return recebidas.poll();
    }

    public boolean estaAtiva() {
        return ativa.get() && connection.isConnected();
    }

    public int getPingMs() {
        return pingMs;
    }

    public String getMotivoFechamento() {
        return motivoFechamento;
    }

    /** Envia aviso de saída e encerra o EndPoint do KryoNet. */
    public void desconectar(String motivo) {
        if (ativa.compareAndSet(true, false)) {
            motivoFechamento = motivo != null ? motivo : "Sessão encerrada.";
            if (connection.isConnected()) {
                connection.sendTCP(new Desconectar(motivoFechamento));
                connection.close();
            }
            endPoint.stop();
        }
    }

    private void encerrarInterno(String motivo) {
        if (ativa.compareAndSet(true, false)) {
            motivoFechamento = motivo;
            if (connection.isConnected()) {
                connection.close();
            }
            endPoint.stop();
        }
    }

    @Override
    public void close() {
        desconectar("Sessão encerrada.");
    }
}
