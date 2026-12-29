package com.jaadu.launcher;

import java.util.ArrayList;
import java.util.List;

/** Ungli ki nishani pehchanne wala code. Point = float[]{x, y}. */
final class Shapes {
    static final int N = 48;
    static final String[] LAT_NAMES = {"Seedhi line —", "V", "Tikona △", "Poora star ★"};
    private static final float[][] LAT = {
            {10, 50, 90, 50},
            {15, 20, 50, 80, 85, 20},
            {50, 12, 90, 82, 10, 82, 50, 12},
            {20, 88, 50, 10, 80, 88, 8, 36, 92, 36, 20, 88}
    };

    static int level(int opens) {
        return Math.min(opens, LAT.length - 1);
    }

    static List<float[]> lat(int level) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < LAT[level].length; i += 2) {
            out.add(new float[]{LAT[level][i], LAT[level][i + 1]});
        }
        return out;
    }

    static String encode(List<float[]> pts) {
        StringBuilder s = new StringBuilder();
        for (float[] q : pts) s.append(Math.round(q[0])).append(',').append(Math.round(q[1])).append(';');
        return s.toString();
    }

    static List<float[]> decode(String s) {
        List<float[]> out = new ArrayList<>();
        for (String pair : s.split(";")) {
            String[] xy = pair.split(",");
            if (xy.length == 2) out.add(new float[]{Float.parseFloat(xy[0]), Float.parseFloat(xy[1])});
        }
        return out;
    }

    static float length(List<float[]> p) {
        float len = 0;
        for (int i = 1; i < p.size(); i++) len += dist(p.get(i - 1), p.get(i));
        return len;
    }

    private static float dist(float[] a, float[] b) {
        return (float) Math.hypot(a[0] - b[0], a[1] - b[1]);
    }

    private static float[][] normalise(List<float[]> p) {
        float[][] o = new float[N][];
        float step = length(p) / (N - 1), acc = 0;
        float[] prev = p.get(0);
        int n = 0;
        o[n++] = prev.clone();
        for (int i = 1; i < p.size(); i++) {
            float[] q = p.get(i);
            float l = dist(prev, q);
            while (step > 0 && l > 0 && acc + l >= step && n < N) {
                float t = (step - acc) / l;
                prev = new float[]{prev[0] + (q[0] - prev[0]) * t, prev[1] + (q[1] - prev[1]) * t};
                o[n++] = prev.clone();
                l = dist(prev, q);
                acc = 0;
            }
            acc += l;
            prev = q;
        }
        while (n < N) o[n++] = p.get(p.size() - 1).clone();

        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float mx = 0, my = 0;
        for (float[] q : o) {
            minX = Math.min(minX, q[0]);
            maxX = Math.max(maxX, q[0]);
            minY = Math.min(minY, q[1]);
            maxY = Math.max(maxY, q[1]);
            mx += q[0] / N;
            my += q[1] / N;
        }
        float size = Math.max(1, Math.max(maxX - minX, maxY - minY));
        for (float[] q : o) {
            q[0] = (q[0] - mx) / size;
            q[1] = (q[1] - my) / size;
        }
        return o;
    }

    /** Jitna chhota number, utni milti-julti shape. */
    static float score(List<float[]> a, List<float[]> b) {
        if (a.size() < 2 || b.size() < 2) return 9;
        float[][] x = normalise(a), y = normalise(b);
        boolean closed = dist(y[0], y[N - 1]) < 0.2f;
        float best = 9;
        for (int dir = 0; dir < 2; dir++) {
            for (int k = 0; k < (closed ? N : 1); k++) {
                float s = 0;
                for (int i = 0; i < N; i++) {
                    int j = (i + k) % N;
                    s += dist(x[i], y[dir == 0 ? j : N - 1 - j]);
                }
                best = Math.min(best, s / N);
            }
        }
        return best;
    }
}
