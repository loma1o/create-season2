package friends.maritime;

/** Which duplicates to keep in a vanilla client smoke burst. */
public final class VillageDetail {
    private VillageDetail() {}

    public static boolean keepPuff(int index, double squaredDistance) {
        return index == 0 || squaredDistance <= 24 * 24 || index == 1 && squaredDistance <= 48 * 48;
    }
}
