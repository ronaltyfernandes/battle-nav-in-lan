package duelo.configuracao;

/**
 * Modalidade da partida atual: contra inteligência artificial local ou duelo em rede local (LAN).
 */
public enum ModoJogo {
    SINGLEPLAYER_IA,
    LAN_HOST,
    LAN_CLIENTE;

    public boolean ehLan() {
        return this != SINGLEPLAYER_IA;
    }
}
