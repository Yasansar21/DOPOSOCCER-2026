package domain;

/** Utilidades geométricas simples (sin depender de Swing/AWT). */
final class Geometria {

    private Geometria() {
    }

    static double limitar(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    /** ¿El círculo (cx,cy,r) toca el rectángulo [x0,x1]x[y0,y1]? */
    static boolean circuloToca(double cx, double cy, double r, double x0, double y0, double x1, double y1) {
        double px = limitar(cx, x0, x1);
        double py = limitar(cy, y0, y1);
        double dx = cx - px;
        double dy = cy - py;
        return dx * dx + dy * dy < r * r;
    }

    static boolean rectangulosSeCruzan(double[] a, double[] b) {
        return a[0] < b[2] && a[2] > b[0] && a[1] < b[3] && a[3] > b[1];
    }
}
