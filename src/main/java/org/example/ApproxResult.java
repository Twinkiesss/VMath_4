package org.example;

import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

public class ApproxResult {
    private final String name;
    private final String formula;
    private final DoubleUnaryOperator f;
    private final double s;
    private final double rms;
    private final double r2;
    private final String r2Message;
    private final Double pearson;
    private final Map<String, Double> params;
    private final List<PointMetrics> pointsData;

    public ApproxResult(String name, String formula, DoubleUnaryOperator f,
                        double s, double rms, double r2, String r2Message,
                        Double pearson, Map<String, Double> params,
                        List<PointMetrics> pointsData) {
        this.name = name;
        this.formula = formula;
        this.f = f;
        this.s = s;
        this.rms = rms;
        this.r2 = r2;
        this.r2Message = r2Message;
        this.params = params;
        this.pointsData = pointsData;

        this.pearson = pearson;
    }

    public String getName() { return name; }
    public String getFormula() { return formula; }
    public DoubleUnaryOperator getF() { return f; }
    public double getRms() { return rms; }
    public double getR2() { return r2; }
    public String getR2Message() { return r2Message; }
    public Double getPearson() { return pearson; }
    public Map<String, Double> getParams() { return params; }
    public List<PointMetrics> getPointsData() { return pointsData; }
}