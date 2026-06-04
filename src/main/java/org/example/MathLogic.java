package org.example;

import java.util.*;
import java.util.function.DoubleUnaryOperator;

public class MathLogic {

    public static double[] solveGauss(double[][] A, double[] B) {
        int n = B.length;
        double[][] M = new double[n][n + 1];

        for (int i = 0; i < n; i++) {
            System.arraycopy(A[i], 0, M[i], 0, n);
            M[i][n] = B[i];
        }

        for (int i = 0; i < n; i++) {
            int maxRow = i;
            double maxValue = Math.abs(M[i][i]);

            for (int k = i + 1; k < n; k++) {
                if (Math.abs(M[k][i]) > maxValue) {
                    maxValue = Math.abs(M[k][i]);
                    maxRow = k;
                }
            }

            double[] temp = M[i];
            M[i] = M[maxRow];
            M[maxRow] = temp;

            if (Math.abs(M[i][i]) < 1e-15) continue;

            for (int k = i + 1; k < n; k++) {
                double tmp = M[k][i] / M[i][i];
                for (int j = i; j <= n; j++) {
                    M[k][j] -= tmp * M[i][j];
                }
            }
        }

        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double sum = 0.0;
            for (int j = i + 1; j < n; j++) {
                sum += M[i][j] * x[j];
            }
            x[i] = (M[i][n] - sum) / M[i][i];
        }
        return x;
    }

    private static class CalcResult {
        final double s;
        final double rms;
        final double r2;
        final List<PointMetrics> pointsArray;

        CalcResult(double s, double rms, double r2, List<PointMetrics> pointsArray) {
            this.s = s;
            this.rms = rms;
            this.r2 = r2;
            this.pointsArray = pointsArray;
        }
    }

    private static CalcResult calcMetrics(List<Point> points, DoubleUnaryOperator f) {
        int n = points.size();
        double s = 0.0;
        double sumY = 0.0;
        List<PointMetrics> pointsArray = new ArrayList<>();

        for (Point p : points) {
            double phi = f.applyAsDouble(p.x());
            double eps = phi - p.y();
            s += eps * eps;
            sumY += p.y();
            pointsArray.add(new PointMetrics(p.x(), p.y(), phi, eps));
        }

        double rms = Math.sqrt(s / n);
        double meanY = sumY / n;

        double sumTotal = 0.0;
        for (Point p : points) {
            sumTotal += Math.pow(p.y() - meanY, 2);
        }

        double r2 = (sumTotal != 0.0) ? 1.0 - (s / sumTotal) : 0.0;

        return new CalcResult(s, rms, r2, pointsArray);
    }

    private static String getR2Message(double r2) {
        if (r2 >= 0.95) return "Высокая точность";

        if (r2 >= 0.75) return "Удовлетворительная";

        if (r2 >= 0.5) return "Слабая";

        return "Недостаточная";
    }

    public static ApproxResult linear(List<Point> points) {
        double n = points.size();
        double sx = 0, sy = 0, sx2 = 0, sxy = 0;

        for (Point p : points) {
            sx += p.x();
            sy += p.y();
            sx2 += p.x() * p.x();
            sxy += p.x() * p.y();
        }

        double[][] A = {{sx2, sx}, {sx, n}};
        double[] B = {sxy, sy};
        double[] coefficients = solveGauss(A, B);

        double a = coefficients[0];
        double b = coefficients[1];

        double meanX = sx / n;
        double meanY = sy / n;

        double num = 0, den1 = 0, den2 = 0;
        for (Point p : points) {
            num += (p.x() - meanX) * (p.y() - meanY);
            den1 += Math.pow(p.x() - meanX, 2);
            den2 += Math.pow(p.y() - meanY, 2);
        }

        double pearson = num / Math.sqrt(den1 * den2);

        DoubleUnaryOperator f = x -> a * x + b;
        CalcResult metrics = calcMetrics(points, f);

        Map<String, Double> params = new HashMap<>();
        params.put("a", a);
        params.put("b", b);

        return new ApproxResult(
                "Линейная",
                String.format("y = %.4fx + %.4f", a, b),
                f, metrics.s, metrics.rms, metrics.r2, getR2Message(metrics.r2),
                pearson, params, metrics.pointsArray
        );
    }

    public static ApproxResult poly2(List<Point> points) {
        double[] sx = new double[5];
        double[] sxy = new double[3];

        for (int k = 0; k < 5; k++) {
            final int kFinal = k;
            sx[k] = points.stream().mapToDouble(p -> Math.pow(p.x(), kFinal)).sum();
        }
        for (int k = 0; k < 3; k++) {
            final int kFinal = k;
            sxy[k] = points.stream().mapToDouble(p -> p.y() * Math.pow(p.x(), kFinal)).sum();
        }

        double[][] A = {
                {sx[4], sx[3], sx[2]},
                {sx[3], sx[2], sx[1]},
                {sx[2], sx[1], sx[0]}
        };
        double[] B = {sxy[2], sxy[1], sxy[0]};
        double[] c = solveGauss(A, B);

        DoubleUnaryOperator f = x -> c[0] * x * x + c[1] * x + c[2];
        CalcResult metrics = calcMetrics(points, f);

        Map<String, Double> params = new HashMap<>();
        params.put("a2", c[0]);
        params.put("a1", c[1]);
        params.put("a0", c[2]);

        return new ApproxResult(
                "Полином 2-й степени",
                String.format("y = %.4fx² + %.4fx + %.4f", c[0], c[1], c[2]),
                f, metrics.s, metrics.rms, metrics.r2, getR2Message(metrics.r2),
                null, params, metrics.pointsArray
        );
    }

    public static ApproxResult poly3(List<Point> points) {
        double[] sx = new double[7];
        double[] sxy = new double[4];

        for (int k = 0; k < 7; k++) {
            final int kFinal = k;
            sx[k] = points.stream().mapToDouble(p -> Math.pow(p.x(), kFinal)).sum();
        }
        for (int k = 0; k < 4; k++) {
            final int kFinal = k;
            sxy[k] = points.stream().mapToDouble(p -> p.y() * Math.pow(p.x(), kFinal)).sum();
        }

        double[][] A = {
                {sx[6], sx[5], sx[4], sx[3]},
                {sx[5], sx[4], sx[3], sx[2]},
                {sx[4], sx[3], sx[2], sx[1]},
                {sx[3], sx[2], sx[1], sx[0]}
        };
        double[] B = {sxy[3], sxy[2], sxy[1], sxy[0]};
        double[] c = solveGauss(A, B);

        DoubleUnaryOperator f = x -> c[0] * x * x * x + c[1] * x * x + c[2] * x + c[3];
        CalcResult metrics = calcMetrics(points, f);

        Map<String, Double> params = new HashMap<>();
        params.put("a3", c[0]);
        params.put("a2", c[1]);
        params.put("a1", c[2]);
        params.put("a0", c[3]);

        return new ApproxResult(
                "Полином 3-й степени",
                String.format("y = %.4fx³ + %.4fx² + %.4fx + %.4f", c[0], c[1], c[2], c[3]),
                f, metrics.s, metrics.rms, metrics.r2, getR2Message(metrics.r2),
                null, params, metrics.pointsArray
        );
    }

    public static ApproxResult expApprox(List<Point> points) {
        if (points.stream().anyMatch(p -> p.y() <= 0)) return null;

        List<Point> linPoints = new ArrayList<>();
        for (Point p : points) {
            linPoints.add(new Point(p.x(), Math.log(p.y())));
        }

        ApproxResult linRes = linear(linPoints);
        double a = Math.exp(linRes.getParams().get("b"));
        double b = linRes.getParams().get("a");

        DoubleUnaryOperator f = x -> a * Math.exp(b * x);
        CalcResult metrics = calcMetrics(points, f);

        Map<String, Double> params = new HashMap<>();
        params.put("a", a);
        params.put("b", b);

        return new ApproxResult(
                "Экспоненциальная",
                String.format("y = %.4f * e^(%.4fx)", a, b),
                f, metrics.s, metrics.rms, metrics.r2, getR2Message(metrics.r2),
                null, params, metrics.pointsArray
        );
    }

    public static ApproxResult logApprox(List<Point> points) {
        if (points.stream().anyMatch(p -> p.x() <= 0))
            return null;

        List<Point> linPoints = new ArrayList<>();
        for (Point p : points) {
            linPoints.add(new Point(Math.log(p.x()), p.y()));
        }

        ApproxResult linRes = linear(linPoints);
        double a = linRes.getParams().get("a");
        double b = linRes.getParams().get("b");

        DoubleUnaryOperator f = x -> a * Math.log(x) + b;
        CalcResult metrics = calcMetrics(points, f);

        Map<String, Double> params = new HashMap<>();
        params.put("a", a);
        params.put("b", b);

        return new ApproxResult(
                "Логарифмическая",
                String.format("y = %.4fln(x) + %.4f", a, b),
                f, metrics.s, metrics.rms, metrics.r2, getR2Message(metrics.r2),
                null, params, metrics.pointsArray
        );
    }

    public static ApproxResult powApprox(List<Point> points) {
        if (points.stream().anyMatch(p -> p.x() <= 0 || p.y() <= 0)) return null;

        List<Point> linPoints = new ArrayList<>();
        for (Point p : points) {
            linPoints.add(new Point(Math.log(p.x()), Math.log(p.y())));
        }

        ApproxResult linRes = linear(linPoints);
        double a = Math.exp(linRes.getParams().get("b"));
        double b = linRes.getParams().get("a");

        DoubleUnaryOperator f = x -> a * Math.pow(x, b);
        CalcResult metrics = calcMetrics(points, f);

        Map<String, Double> params = new HashMap<>();
        params.put("a", a);
        params.put("b", b);

        return new ApproxResult(
                "Степенная",
                String.format("y = %.4f * x^%.4f", a, b),
                f, metrics.s, metrics.rms, metrics.r2, getR2Message(metrics.r2),
                null, params, metrics.pointsArray
        );
    }
}