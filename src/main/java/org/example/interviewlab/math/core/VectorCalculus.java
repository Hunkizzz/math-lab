package org.example.interviewlab.math.core;

import java.util.Map;

/**
 * Numerical vector-calculus operations used by the flux/theorem demonstrations.
 */
public final class VectorCalculus {

    private VectorCalculus() {
    }

    /**
     * Outward flux of F=(P,Q,R) through the sphere x²+y²+z²=radius².
     */
    public static double fluxSphere(Expr p, Expr q, Expr r, double radius, int steps) {
        if (radius <= 0 || steps < 2) {
            throw new IllegalArgumentException("Радиус и steps должны быть положительными");
        }
        double dTheta = Math.PI / steps;
        double dPhi = 2 * Math.PI / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double theta = (i + 0.5) * dTheta;
            for (int j = 0; j < steps; j++) {
                double phi = (j + 0.5) * dPhi;
                double sinTheta = Math.sin(theta);
                double x = radius * sinTheta * Math.cos(phi);
                double y = radius * sinTheta * Math.sin(phi);
                double z = radius * Math.cos(theta);
                Map<String, Double> point = Map.of("x", x, "y", y, "z", z);
                double nx = sinTheta * Math.cos(phi);
                double ny = sinTheta * Math.sin(phi);
                double nz = Math.cos(theta);
                double dS = radius * radius * sinTheta * dTheta * dPhi;
                sum += (p.eval(point) * nx + q.eval(point) * ny + r.eval(point) * nz) * dS;
            }
        }
        return sum;
    }

    /**
     * Outward flux through the lateral surface of a cylinder (caps excluded).
     */
    public static double fluxCylinder(Expr p, Expr q, Expr r, double radius, double height,
                                      int steps) {
        if (radius <= 0 || height <= 0 || steps < 2) {
            throw new IllegalArgumentException("Радиус, высота и steps должны быть положительными");
        }
        double dPhi = 2 * Math.PI / steps;
        double dz = height / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double phi = (i + 0.5) * dPhi;
            double x = radius * Math.cos(phi);
            double y = radius * Math.sin(phi);
            for (int j = 0; j < steps; j++) {
                double z = (j + 0.5) * dz;
                Map<String, Double> point = Map.of("x", x, "y", y, "z", z);
                double nx = Math.cos(phi);
                double ny = Math.sin(phi);
                sum += (p.eval(point) * nx + q.eval(point) * ny) * radius * dPhi * dz;
            }
        }
        return sum;
    }

    public static double divergence(Expr p, Expr q, Expr r, double x, double y, double z) {
        Map<String, Double> point = Map.of("x", x, "y", y, "z", z);
        return Numeric.partialDerivative(p, "x", point)
                + Numeric.partialDerivative(q, "y", point)
                + Numeric.partialDerivative(r, "z", point);
    }

    /**
     * Curl components (∂R/∂y−∂Q/∂z, ∂P/∂z−∂R/∂x, ∂Q/∂x−∂P/∂y).
     */
    public static double[] curl(Expr p, Expr q, Expr r, double x, double y, double z) {
        Map<String, Double> point = Map.of("x", x, "y", y, "z", z);
        return new double[]{
                Numeric.partialDerivative(r, "y", point) - Numeric.partialDerivative(q, "z", point),
                Numeric.partialDerivative(p, "z", point) - Numeric.partialDerivative(r, "x", point),
                Numeric.partialDerivative(q, "x", point) - Numeric.partialDerivative(p, "y", point)
        };
    }

    /**
     * Volume integral of the divergence over a ball, used to illustrate Gauss's theorem.
     */
    public static double divergenceIntegralSphere(Expr divergence, double radius, int steps) {
        if (radius <= 0 || steps < 2) {
            throw new IllegalArgumentException("Радиус и steps должны быть положительными");
        }
        double dr = radius / steps;
        double dTheta = Math.PI / steps;
        double dPhi = 2 * Math.PI / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double r = (i + 0.5) * dr;
            for (int j = 0; j < steps; j++) {
                double theta = (j + 0.5) * dTheta;
                for (int k = 0; k < steps; k++) {
                    double phi = (k + 0.5) * dPhi;
                    double x = r * Math.sin(theta) * Math.cos(phi);
                    double y = r * Math.sin(theta) * Math.sin(phi);
                    double z = r * Math.cos(theta);
                    double dV = r * r * Math.sin(theta) * dr * dTheta * dPhi;
                    sum += divergence.eval(Map.of("x", x, "y", y, "z", z)) * dV;
                }
            }
        }
        return sum;
    }

    /**
     * Stokes/Green check on the flat disk z=0: circulation along the boundary circle versus the
     * flux of curl through the disk. Only the z-component of curl contributes.
     */
    public static StokesResult stokesDisk(Expr p, Expr q, Expr r, double radius, int steps) {
        if (radius <= 0 || steps < 2) {
            throw new IllegalArgumentException("Радиус и steps должны быть положительными");
        }
        double circulation = 0;
        double dT = 2 * Math.PI / steps;
        for (int i = 0; i < steps; i++) {
            double t = (i + 0.5) * dT;
            double x = radius * Math.cos(t);
            double y = radius * Math.sin(t);
            Map<String, Double> point = Map.of("x", x, "y", y, "z", 0.0);
            circulation += (p.eval(point) * (-radius * Math.sin(t))
                    + q.eval(point) * (radius * Math.cos(t))) * dT;
        }
        double curlFlux = 0;
        double dr = radius / steps;
        for (int i = 0; i < steps; i++) {
            double rr = (i + 0.5) * dr;
            for (int j = 0; j < steps; j++) {
                double phi = (j + 0.5) * 2 * Math.PI / steps;
                double x = rr * Math.cos(phi);
                double y = rr * Math.sin(phi);
                Map<String, Double> point = Map.of("x", x, "y", y, "z", 0.0);
                double curlZ = Numeric.partialDerivative(q, "x", point)
                        - Numeric.partialDerivative(p, "y", point);
                curlFlux += curlZ * rr * dr * (2 * Math.PI / steps);
            }
        }
        return new StokesResult(circulation, curlFlux);
    }

    /**
     * General Stokes check for a parametric surface r(u,v) over a rectangle. The flux of curl(F)
     * through the surface is compared with the circulation along the parameter-rectangle boundary.
     * Derivatives are numerical; the surface must be regular and consistently oriented.
     */
    public static StokesResult stokesParametric(Expr p, Expr q, Expr r, Expr xExpr, Expr yExpr, Expr zExpr,
                                                double u0, double u1, double v0, double v1,
                                                int steps) {
        if (steps < 2 || u1 <= u0 || v1 <= v0) {
            throw new IllegalArgumentException("Нужны корректные пределы и steps ≥ 2");
        }
        double du = (u1 - u0) / steps;
        double dv = (v1 - v0) / steps;
        double flux = 0;
        for (int i = 0; i < steps; i++) {
            double u = u0 + (i + 0.5) * du;
            for (int j = 0; j < steps; j++) {
                double v = v0 + (j + 0.5) * dv;
                double h = Math.cbrt(1e-6) * Math.max(1, Math.max(Math.abs(u), Math.abs(v)));
                double[] ru = derivative(xExpr, yExpr, zExpr, u, v, h, true);
                double[] rv = derivative(xExpr, yExpr, zExpr, u, v, h, false);
                double[] cross = cross(ru, rv);
                Map<String, Double> point = Map.of("x", xExpr.eval(Map.of("u", u, "v", v)),
                        "y", yExpr.eval(Map.of("u", u, "v", v)),
                        "z", zExpr.eval(Map.of("u", u, "v", v)));
                double[] curl = curl(p, q, r,
                        point.get("x"), point.get("y"), point.get("z"));
                flux += (curl[0] * cross[0] + curl[1] * cross[1] + curl[2] * cross[2]) * du * dv;
            }
        }
        double circulation = 0;
        // v = v0, u from u0 to u1
        circulation += edge(p, q, r, xExpr, yExpr, zExpr, u0, u1, v0, v0, steps, true);
        // u = u1, v from v0 to v1
        circulation += edge(p, q, r, xExpr, yExpr, zExpr, u1, u1, v0, v1, steps, false);
        // v = v1, u from u1 to u0 (reverse)
        circulation += edge(p, q, r, xExpr, yExpr, zExpr, u1, u0, v1, v1, steps, true);
        // u = u0, v from v1 to v0 (reverse)
        circulation += edge(p, q, r, xExpr, yExpr, zExpr, u0, u0, v1, v0, steps, false);
        return new StokesResult(circulation, flux);
    }

    private static double edge(Expr p, Expr q, Expr r, Expr xExpr, Expr yExpr, Expr zExpr,
                               double fromU, double toU, double fromV, double toV,
                               int steps, boolean alongU) {
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double t = (i + 0.5) / steps;
            if (alongU) {
                double u = fromU + (toU - fromU) * t;
                double v = fromV;
                double h = Math.cbrt(1e-6) * Math.max(1, Math.abs(u));
                double[] ru = derivative(xExpr, yExpr, zExpr, u, v, h, true);
                sum += velocityDot(p, q, r, xExpr, yExpr, zExpr, u, v, ru)
                        * (toU - fromU) / steps;
            } else {
                double u = fromU;
                double v = fromV + (toV - fromV) * t;
                double h = Math.cbrt(1e-6) * Math.max(1, Math.abs(v));
                double[] rv = derivative(xExpr, yExpr, zExpr, u, v, h, false);
                sum += velocityDot(p, q, r, xExpr, yExpr, zExpr, u, v, rv)
                        * (toV - fromV) / steps;
            }
        }
        return sum;
    }

    private static double velocityDot(Expr p, Expr q, Expr r, Expr xExpr, Expr yExpr,
                                      Expr zExpr, double u, double v, double[] tangent) {
        Map<String, Double> point = Map.of("x", xExpr.eval(Map.of("u", u, "v", v)),
                "y", yExpr.eval(Map.of("u", u, "v", v)),
                "z", zExpr.eval(Map.of("u", u, "v", v)));
        return p.eval(point) * tangent[0] + q.eval(point) * tangent[1]
                + r.eval(point) * tangent[2];
    }

    private static double[] derivative(Expr xExpr, Expr yExpr, Expr zExpr,
                                       double u, double v, double h, boolean alongU) {
        if (alongU) {
            return new double[]{
                    (xExpr.eval(Map.of("u", u + h, "v", v)) - xExpr.eval(Map.of("u", u - h, "v", v))) / (2 * h),
                    (yExpr.eval(Map.of("u", u + h, "v", v)) - yExpr.eval(Map.of("u", u - h, "v", v))) / (2 * h),
                    (zExpr.eval(Map.of("u", u + h, "v", v)) - zExpr.eval(Map.of("u", u - h, "v", v))) / (2 * h)
            };
        }
        return new double[]{
                (xExpr.eval(Map.of("u", u, "v", v + h)) - xExpr.eval(Map.of("u", u, "v", v - h))) / (2 * h),
                (yExpr.eval(Map.of("u", u, "v", v + h)) - yExpr.eval(Map.of("u", u, "v", v - h))) / (2 * h),
                (zExpr.eval(Map.of("u", u, "v", v + h)) - zExpr.eval(Map.of("u", u, "v", v - h))) / (2 * h)
        };
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]
        };
    }

    /**
     * Flux ∬ F·(r_u × r_v) du dv through a parametric surface.
     */
    public static double fluxParametric(Expr p, Expr q, Expr r,
                                        Expr xExpr, Expr yExpr, Expr zExpr,
                                        double u0, double u1, double v0, double v1,
                                        int steps) {
        if (steps < 2 || u1 <= u0 || v1 <= v0) {
            throw new IllegalArgumentException("Нужны корректные пределы и steps ≥ 2");
        }
        double du = (u1 - u0) / steps;
        double dv = (v1 - v0) / steps;
        double sum = 0;
        for (int i = 0; i < steps; i++) {
            double u = u0 + (i + 0.5) * du;
            for (int j = 0; j < steps; j++) {
                double v = v0 + (j + 0.5) * dv;
                double h = Math.cbrt(1e-6) * Math.max(1, Math.max(Math.abs(u), Math.abs(v)));
                double[] ru = derivative(xExpr, yExpr, zExpr, u, v, h, true);
                double[] rv = derivative(xExpr, yExpr, zExpr, u, v, h, false);
                double[] normal = cross(ru, rv);
                Map<String, Double> point = Map.of("x", xExpr.eval(Map.of("u", u, "v", v)),
                        "y", yExpr.eval(Map.of("u", u, "v", v)),
                        "z", zExpr.eval(Map.of("u", u, "v", v)));
                sum += (p.eval(point) * normal[0] + q.eval(point) * normal[1]
                        + r.eval(point) * normal[2]) * du * dv;
            }
        }
        return sum;
    }

    /**
     * Numerical Gauss check for a closed surface that is star-shaped with respect to the origin.
     * The volume integral is assembled from tetrahedra (origin + surface triangles), evaluating
     * divergence at each tetrahedron centroid. This is an approximation with a clear geometric
     * precondition, not a general proof for arbitrary closed surfaces.
     */
    public static GaussResult gaussParametric(Expr p, Expr q, Expr r,
                                              Expr xExpr, Expr yExpr, Expr zExpr,
                                              double u0, double u1, double v0, double v1,
                                              int steps) {
        double flux = fluxParametric(p, q, r, xExpr, yExpr, zExpr, u0, u1, v0, v1, steps);
        double du = (u1 - u0) / steps;
        double dv = (v1 - v0) / steps;
        double[] reference = surfaceCentroid(xExpr, yExpr, zExpr, u0, u1, v0, v1, steps);
        double volume = 0;
        double divergenceIntegral = 0;
        for (int i = 0; i < steps; i++) {
            double u = u0 + i * du;
            double uNext = u + du;
            for (int j = 0; j < steps; j++) {
                double v = v0 + j * dv;
                double vNext = v + dv;
                double[] a = point(xExpr, yExpr, zExpr, u, v);
                double[] b = point(xExpr, yExpr, zExpr, uNext, v);
                double[] c = point(xExpr, yExpr, zExpr, uNext, vNext);
                double[] d = point(xExpr, yExpr, zExpr, u, vNext);
                divergenceIntegral += tetraContribution(p, q, r, a, b, c, reference);
                divergenceIntegral += tetraContribution(p, q, r, a, c, d, reference);
                volume += Math.abs(tetraVolume(a, b, c, reference));
                volume += Math.abs(tetraVolume(a, c, d, reference));
            }
        }
        return new GaussResult(flux, divergenceIntegral, volume, flux - divergenceIntegral);
    }

    private static double[] surfaceCentroid(Expr xExpr, Expr yExpr, Expr zExpr,
                                            double u0, double u1, double v0, double v1,
                                            int steps) {
        double[] sum = new double[3];
        int count = 0;
        for (int i = 0; i <= steps; i++) {
            double u = u0 + (u1 - u0) * i / steps;
            for (int j = 0; j <= steps; j++) {
                double v = v0 + (v1 - v0) * j / steps;
                double[] p = point(xExpr, yExpr, zExpr, u, v);
                sum[0] += p[0];
                sum[1] += p[1];
                sum[2] += p[2];
                count++;
            }
        }
        return new double[]{sum[0] / count, sum[1] / count, sum[2] / count};
    }

    private static double tetraContribution(Expr p, Expr q, Expr r,
                                            double[] a, double[] b, double[] c,
                                            double[] reference) {
        double volume = Math.abs(tetraVolume(a, b, c, reference));
        if (volume == 0) {
            return 0;
        }
        double cx = (a[0] + b[0] + c[0] + reference[0]) / 4;
        double cy = (a[1] + b[1] + c[1] + reference[1]) / 4;
        double cz = (a[2] + b[2] + c[2] + reference[2]) / 4;
        return divergence(p, q, r, cx, cy, cz) * volume;
    }

    private static double tetraVolume(double[] a, double[] b, double[] c, double[] reference) {
        double ax = a[0] - reference[0];
        double ay = a[1] - reference[1];
        double az = a[2] - reference[2];
        double bx = b[0] - reference[0];
        double by = b[1] - reference[1];
        double bz = b[2] - reference[2];
        double cx = c[0] - reference[0];
        double cy = c[1] - reference[1];
        double cz = c[2] - reference[2];
        return (ax * (by * cz - bz * cy)
                - ay * (bx * cz - bz * cx)
                + az * (bx * cy - by * cx)) / 6.0;
    }

    private static double[] point(Expr xExpr, Expr yExpr, Expr zExpr, double u, double v) {
        Map<String, Double> params = Map.of("u", u, "v", v);
        return new double[]{xExpr.eval(params), yExpr.eval(params), zExpr.eval(params)};
    }

    public record StokesResult(double circulation, double curlFlux) {
    }

    public record GaussResult(double flux, double divergenceIntegral, double volume,
                              double difference) {
    }
}

