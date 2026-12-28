package io.github.wkeremtech.hagglebook;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One villager or wandering trader and what it offered last time. */
public final class Trader {
    public static final class Offer {
        public String id = "";
        public String name = "";
        public String extra = "";
        public int count;
        public String costId = "";
        public String cost = "";
        public int costCount;
        public String cost2 = "";
        public int cost2Count;
        public boolean soldOut;

        /** Every word of the query has to appear somewhere. */
        public boolean matches(String query) {
            String text = (name + " " + extra + " " + cost + " " + cost2 + " " + id.replace('_', ' ')).toLowerCase(Locale.ROOT);
            for (String word : query.split("\\s+")) if (!text.contains(word)) return false;
            return true;
        }

        public String price() {
            return costCount + " " + cost + (cost2.isEmpty() ? "" : " + " + cost2Count + " " + cost2);
        }

        /** What one piece costs, for sorting. Offers paid in emeralds come first. */
        public double unitPrice() {
            double each = costCount / (double) Math.max(1, count);
            return costId.equals("minecraft:emerald") ? each : 100000 + each;
        }
    }

    public String uuid = "";
    public String name = "";
    public int level;
    public String dimension = "";
    public int x;
    public int y;
    public int z;
    public long seen;
    public List<Offer> offers = new ArrayList<>();

    public double distance(double px, double py, double pz) {
        double dx = x + 0.5 - px;
        double dy = y - py;
        double dz = z + 0.5 - pz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
