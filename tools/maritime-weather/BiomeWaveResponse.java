package friends.maritime;

/** Per-object physical ocean state; renderer-owned states keep the identity gain. */
public interface BiomeWaveResponse {
    double friends$biomeWaveGain();
    void friends$biomeWaveGain(double gain);
}
