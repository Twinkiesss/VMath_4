package org.example;

public class PointMetrics {
    private final double x;
    private final double y;
    private final double phi;
    private final double eps;

    public PointMetrics(double x, double y, double phi, double eps) {
        this.x = x;
        this.y = y;
        this.phi = phi;
        this.eps = eps;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getPhi() { return phi; }
    public double getEps() { return eps; }
}