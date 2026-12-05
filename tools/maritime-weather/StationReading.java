package friends.maritime;

public interface StationReading {
    float friends$speed();
    int friends$bearing();
    boolean friends$update(float speed, int bearing);
}
