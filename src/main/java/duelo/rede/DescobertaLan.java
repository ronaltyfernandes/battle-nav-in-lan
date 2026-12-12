package duelo.rede;

import com.esotericsoftware.kryonet.Client;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Descoberta de salas na rede local via {@code Client.discoverHosts} do KryoNet
 * e listagem dos endereços IPv4 locais da máquina.
 */
public final class DescobertaLan {

    private DescobertaLan() {
    }

    /** Sala encontrada na rede local pelo scanner UDP do KryoNet. */
    public record SalaDescoberta(String ip, int portaTcp) {
    }

    /** Busca hosts KryoNet ativos na rede local pela porta UDP padrão. */
    public static List<SalaDescoberta> buscarSalas(int tempoEsperaMs) {
        Client scanner = new Client();
        Set<String> ipsEncontrados = new LinkedHashSet<>();
        try {
            List<InetAddress> hosts = scanner.discoverHosts(ProtocoloLan.PORTA_UDP_DESCOBERTA, tempoEsperaMs);
            for (InetAddress addr : hosts) {
                if (addr != null) {
                    ipsEncontrados.add(addr.getHostAddress());
                }
            }
        } finally {
            scanner.close();
        }
        List<SalaDescoberta> salas = new ArrayList<>(ipsEncontrados.size());
        for (String ip : ipsEncontrados) {
            salas.add(new SalaDescoberta(ip, ProtocoloLan.PORTA_TCP_PADRAO));
        }
        return salas;
    }

    /** Lista os IPs IPv4 locais da máquina priorizando adaptadores físicos de Wi-Fi/Ethernet. */
    public static List<String> listarIpsLocais() {
        record CandidatoIp(String ip, int prioridade) {
        }
        List<CandidatoIp> candidatos = new ArrayList<>();
        try {
            for (NetworkInterface iface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) {
                    continue;
                }
                String descricao = (iface.getName() + " " + iface.getDisplayName()).toLowerCase(Locale.ROOT);
                boolean adaptadorVirtual = descricao.contains("wsl") || descricao.contains("hyper-v")
                        || descricao.contains("vethernet") || descricao.contains("docker")
                        || descricao.contains("virtualbox") || descricao.contains("vmware")
                        || descricao.contains("loopback");

                for (InetAddress addr : Collections.list(iface.getInetAddresses())) {
                    if (!(addr instanceof Inet4Address) || addr.isLoopbackAddress() || addr.isLinkLocalAddress()) {
                        continue;
                    }
                    String ip = addr.getHostAddress();
                    int prioridade = adaptadorVirtual ? 30 : (addr.isSiteLocalAddress() ? 10 : 20);
                    if (!adaptadorVirtual && ip.startsWith("192.168.")) {
                        prioridade = 5;
                    }
                    candidatos.add(new CandidatoIp(ip, prioridade));
                }
            }
        } catch (SocketException ignorado) {
        }
        candidatos.sort(Comparator.comparingInt(CandidatoIp::prioridade));
        List<String> ips = new ArrayList<>();
        for (CandidatoIp c : candidatos) {
            if (!ips.contains(c.ip())) {
                ips.add(c.ip());
            }
        }
        if (ips.isEmpty()) {
            ips.add("127.0.0.1");
        }
        return ips;
    }
}
