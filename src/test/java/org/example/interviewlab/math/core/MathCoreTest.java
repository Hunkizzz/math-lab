package org.example.interviewlab.math.core;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathCoreTest {

    @Test
    void rationalIsNormalisedAndExact() {
        Rational third = Rational.of(2, 6);
        assertEquals("1/3", third.toString());
        assertEquals(Rational.of(2, 3), third.add(third));
        assertEquals(Rational.of(1, 1), third.multiply(Rational.of(3)));
        assertEquals(Rational.of(1, 4), Rational.parse("0.25"));
        assertThrows(ArithmeticException.class, () -> third.divide(Rational.ZERO));
    }

    @Test
    void matrixMultiplicationTransposeAndDeterminant() {
        RMatrix a = RMatrix.parse("1 2\n3 4");
        RMatrix b = RMatrix.parse("5 6\n7 8");
        RMatrix product = a.multiply(b);
        assertEquals("19 22\n43 50", product.toString());
        assertEquals("1 3\n2 4", a.transpose().toString());
        assertEquals(Rational.of(-2), a.determinant().value());
        assertEquals(Rational.of(0), RMatrix.parse("1 2\n2 4").determinant().value());
        assertTrue(a.determinant().steps().size() >= 1);
    }

    @Test
    void inverseAndLinearSolveAreExact() {
        RMatrix a = RMatrix.parse("2 1\n1 3");
        RMatrix inverse = a.inverse();
        assertEquals("3/5 -1/5\n-1/5 2/5", inverse.toString());
        RMatrix solution = a.solve(RMatrix.parse("5\n10"));
        assertEquals("1", solution.get(0, 0).toString());
        assertEquals("3", solution.get(1, 0).toString());
        assertEquals(2, a.rank());
    }

    @Test
    void expressionParserAndDerivative() {
        Expr expr = Expr.parse("sin(x^2) + 3*x");
        assertEquals(Math.sin(4) + 6, expr.eval(Map.of("x", 2.0)), 1e-9);
        Expr derivative = Symbolic.derivative(expr, "x");
        assertEquals(2 * 2 * Math.cos(4) + 3, derivative.eval(Map.of("x", 2.0)), 1e-6);
        assertEquals("x + 1", Symbolic.simplify(Expr.parse("x + 0 + 1")).toText());
        assertEquals(15, Symbolic.expand(Expr.parse("(x+1)^2 - 1")).eval(Map.of("x", 3.0)), 1e-9);
    }

    @Test
    void firstAndSecondKindDiscontinuitiesAreClassified() {
        Numeric.LimitResult jump = Numeric.limit(Expr.parse("abs(x)/x"), "x", 0);
        assertFalse(jump.exists());
        assertTrue(jump.classification().contains("первого рода"), jump.classification());

        Numeric.LimitResult infinite = Numeric.limit(Expr.parse("1/x"), "x", 0);
        assertFalse(infinite.exists());
        assertTrue(infinite.classification().contains("второго рода"), infinite.classification());

        Numeric.LimitResult removable = Numeric.limit(Expr.parse("(x^2-1)/(x-1)"), "x", 1);
        assertTrue(removable.exists());
        assertEquals(2, removable.limit(), 1e-4);
        assertTrue(removable.classification().contains("устранимый"), removable.classification());
    }

    @Test
    void taylorAndIntegrationMatchKnownValues() {
        Symbolic.TaylorResult taylor = Symbolic.taylor(Expr.parse("exp(x)"), "x", 0, 4);
        assertEquals(1, taylor.polynomial().eval(Map.of("x", 0.0)), 1e-12);
        assertEquals(1 + 1 + 0.5 + 1.0 / 6 + 1.0 / 24,
                taylor.polynomial().eval(Map.of("x", 1.0)), 1e-12);
        double integral = Numeric.integrateSimpson(Expr.parse("x^2"), "x", 0, 1, 200);
        assertEquals(1.0 / 3, integral, 1e-6);
        double root = Numeric.bisection(Expr.parse("x^2-2"), "x", 0, 2, 1e-12, 100);
        assertEquals(Math.sqrt(2), root, 1e-9);
    }

    @Test
    void combinatoricsAreExact() {
        assertEquals("120", Combinatorics.factorial(5).toString());
        assertEquals("10", Combinatorics.combinations(5, 2).toString());
        assertEquals("20", Combinatorics.permutations(5, 2).toString());
        assertEquals("42", Combinatorics.catalan(5).toString());
        assertEquals("[1, 4, 6, 4, 1]", Combinatorics.pascalRow(4).toString());
        assertEquals("6", Combinatorics.latticePaths(2, 2).toString());
    }

    @Test
    void seriesConvergenceTestsAreExplicit() {
        Series.Convergence geometric = Series.geometric(1, 0.5);
        assertTrue(geometric.converges());
        assertEquals(2.0, 1.0 / (1 - 0.5), 1e-12);
        assertEquals(1.875, Series.geometricSum(1, 0.5, 4), 1e-12);

        Series.Convergence ratio = Series.ratioTest(Expr.parse("1/2^n"), "n");
        assertTrue(ratio.converges(), ratio.detail());
        Series.Convergence harmonic = Series.ratioTest(Expr.parse("1/n"), "n");
        assertFalse(harmonic.converges());
        assertTrue(harmonic.detail().contains("1"), harmonic.detail());
        Series.Convergence root = Series.rootTest(Expr.parse("1/2^n"), "n");
        assertTrue(root.converges(), root.detail());
    }
    @Test
    void luDecompositionSatisfiesPaEqualsLu() {
        RMatrix a = RMatrix.parse("4 3\n6 3");
        RMatrix.LuResult lu = a.lu();
        assertEquals(a.toString(), lu.p().multiply(a).toString());
        assertEquals(lu.p().multiply(a).toString(), lu.l().multiply(lu.u()).toString());
        assertThrows(ArithmeticException.class, () -> RMatrix.parse("1 2\n2 4").lu());
    }

    @Test
    void epsilonDeltaCheckIsNumericalButHonest() {
        Numeric.EpsilonDeltaResult bad = Numeric.checkEpsilonDelta(
                Expr.parse("x^2"), "x", 2, 4, 0.01, 1.0);
        assertFalse(bad.satisfied());
        assertTrue(bad.maxDeviation() > 0.01);
        double delta = Numeric.suggestDelta(Expr.parse("x^2"), "x", 2, 4, 0.01);
        assertTrue(delta > 0 && delta < 0.01, "delta=" + delta);
        assertTrue(Numeric.checkEpsilonDelta(Expr.parse("x^2"), "x", 2, 4, 0.01, delta)
                .satisfied());
    }

    @Test
    void doubleIntegralOverTriangularRegion() {
        double value = Numeric.integrateRegion(Expr.parse("x*y"), "x", "y",
                0, 1, Expr.num(0), Expr.var("x"), 400);
        assertEquals(0.125, value, 1e-4);
    }
    @Test
    void surfaceIntegralsUseExplicitParameterisation() {
        double sphereArea = Numeric.integrateSphereSurface(Expr.num(1), 2, 120);
        assertEquals(16 * Math.PI, sphereArea, 1e-2);
        double cylinderArea = Numeric.integrateCylinderSurface(Expr.num(1), 1, 2, 160);
        assertEquals(4 * Math.PI, cylinderArea, 1e-2);
        double zAverage = Numeric.integrateSphereSurface(Expr.var("z"), 1, 160);
        assertEquals(0, zAverage, 1e-6);
    }
    @Test
    void qrDecompositionAndSymmetricEigenvalues() {
        DMatrix a = DMatrix.parse("1 1\n1 0\n0 1");
        DMatrix.QrResult qr = a.qr();
        assertMatrixEquals(a.toArray(), qr.q().multiply(qr.r()).toArray(), 1e-9);
        DMatrix qTq = qr.q().transpose().multiply(qr.q());
        assertMatrixEquals(new double[][]{{1, 0}, {0, 1}}, qTq.toArray(), 1e-9);

        DMatrix symmetric = DMatrix.parse("2 1\n1 2");
        DMatrix.EigenResult eigen = symmetric.jacobiEigen(100);
        assertEquals(3, eigen.values()[0], 1e-9);
        assertEquals(1, eigen.values()[1], 1e-9);
        for (int c = 0; c < 2; c++) {
            double[] vector = {eigen.vectors().get(0, c), eigen.vectors().get(1, c)};
            double left = 2 * vector[0] + vector[1];
            double right = 2 * vector[1] + vector[0];
            assertEquals(eigen.values()[c] * vector[0], left, 1e-9);
            assertEquals(eigen.values()[c] * vector[1], right, 1e-9);
        }
    }

    @Test
    void fourierCoefficientsRecoverSine() {
        Fourier.Series series = Fourier.coefficients(Expr.parse("sin(x)"), 3, 400);
        assertEquals(0, series.a0(), 1e-6);
        assertEquals(1, series.bn()[1], 1e-3);
        assertEquals(1, series.at(Math.PI / 2), 1e-3);
        assertTrue(Math.abs(series.an()[1]) < 1e-3);
    }
    @Test
    void partialDerivativesAndGradient() {
        Expr f = Expr.parse("x^2*y + sin(x)");
        double[] gradient = Numeric.gradient(f, "x", "y", 1, 2);
        assertEquals(4 + Math.cos(1), gradient[0], 1e-5);
        assertEquals(1, gradient[1], 1e-6);
    }
    @Test
    void svdReconstructsRectangularMatrix() {
        DMatrix a = DMatrix.parse("1 2\n3 4\n5 6");
        DMatrix.SvdResult svd = a.svd();
        assertMatrixEquals(a.toArray(), svd.reconstruct().toArray(), 1e-7);
        assertTrue(svd.singularValues()[0] > svd.singularValues()[1]);
        DMatrix diagonal = DMatrix.parse("3 0\n0 -2");
        DMatrix.SvdResult diag = diagonal.svd();
        assertMatrixEquals(diagonal.toArray(), diag.reconstruct().toArray(), 1e-9);
    }

    @Test
    void fluxSphereMatchesGaussTheoremForRadialField() {
        Expr x = Expr.var("x");
        Expr y = Expr.var("y");
        Expr z = Expr.var("z");
        double flux = VectorCalculus.fluxSphere(x, y, z, 2, 160);
        assertEquals(32 * Math.PI, flux, 1e-2);
        assertEquals(3, VectorCalculus.divergence(x, y, z, 1, 2, 3), 1e-5);
        double zeroFlux = VectorCalculus.fluxSphere(Expr.num(0), Expr.num(0), Expr.num(1), 2, 160);
        assertEquals(0, zeroFlux, 1e-6);
    }
    @Test
    void generalComplexEigenvalues() {
        DMatrix rotation = DMatrix.parse("0 -1\n1 0");
        DMatrix.ComplexEigenResult rotationEigen = rotation.eigenvalues();
        assertEquals(0, rotationEigen.values()[0].re(), 1e-9);
        assertEquals(1, Math.abs(rotationEigen.values()[0].im()), 1e-9);

        DMatrix triangular = DMatrix.parse("2 1\n0 3");
        DMatrix.ComplexEigenResult triangularEigen = triangular.eigenvalues();
        assertEquals(3, triangularEigen.values()[0].re(), 1e-8);
        assertEquals(2, triangularEigen.values()[1].re(), 1e-8);
        assertEquals(0, triangularEigen.values()[0].im(), 1e-9);
    }
    @Test
    void gaussAndStokesChecksAreNumerical() {
        Expr x = Expr.var("x");
        Expr y = Expr.var("y");
        Expr z = Expr.var("z");
        double sphereFlux = VectorCalculus.fluxSphere(x, y, z, 2, 120);
        double volumeDivergence = VectorCalculus.divergenceIntegralSphere(Expr.num(3), 2, 80);
        assertEquals(sphereFlux, volumeDivergence, 0.2);
        VectorCalculus.StokesResult stokes = VectorCalculus.stokesDisk(
                new Expr.Neg(y), x, Expr.num(0), 1, 200);
        assertEquals(2 * Math.PI, stokes.circulation(), 1e-2);
        assertEquals(stokes.circulation(), stokes.curlFlux(), 1e-2);
    }
    @Test
    void symbolicIntegrationForSupportedExpressions() {
        Expr polynomial = Expr.parse("x^2 + 3*x + 1");
        Expr antiderivative = Symbolic.integrate(polynomial, "x");
        Expr recovered = Symbolic.derivative(antiderivative, "x");
        for (double x : new double[]{-2, 0, 1, 3}) {
            assertEquals(polynomial.eval(Map.of("x", x)),
                    recovered.eval(Map.of("x", x)), 1e-8);
        }
        Expr sinIntegral = Symbolic.integrate(Expr.parse("sin(x)"), "x");
        assertEquals(-Math.cos(1), sinIntegral.eval(Map.of("x", 1.0)), 1e-9);
        Expr byParts = Symbolic.integrate(Expr.parse("x*sin(x)"), "x");
        Expr byPartsDerivative = Symbolic.derivative(byParts, "x");
        for (double x : new double[]{0.5, 1, 2}) {
            assertEquals(x * Math.sin(x), byPartsDerivative.eval(Map.of("x", x)), 1e-7);
        }
        for (String expression : java.util.List.of("sin(2*x)", "exp(3*x)", "(2*x+1)^3", "1/(2*x+5)", "1/(x^2+1)", "x/(x^2+4)", "1/(x^2-4)", "sin(x)^2", "cos(x)^2", "tan(x)", "x^2*exp(x)", "x^2*sin(x)", "x^3*cos(x)", "x^2*ln(x)", "1/(x^2-3*x+2)", "(2*x+1)/(x^2-1)", "1/(x^2+2*x+5)", "(x+1)/(x^2+2*x+1)")) {
            Expr f = Expr.parse(expression);
            Expr affineAnti = Symbolic.integrate(f, "x");
            Expr affineDerivative = Symbolic.derivative(affineAnti, "x");
            for (double x : new double[]{0.2, 0.7, 1.3}) {
                assertEquals(f.eval(Map.of("x", x)), affineDerivative.eval(Map.of("x", x)), 1e-6,
                        expression);
            }
        }
        assertThrows(IllegalArgumentException.class,
                () -> Symbolic.integrate(Expr.parse("x*cos(x)*exp(x)"), "x"));
    }
    @Test
    void linearSystemsAreSolvedAndChecked() {
        LinearSystem.Result unique = LinearSystem.solve(
                java.util.List.of("x + y = 3", "2*x - y = 0"), java.util.List.of("x", "y"));
        assertTrue(unique.unique());
        assertEquals(1, unique.values()[0], 1e-9);
        assertEquals(2, unique.values()[1], 1e-9);

        LinearSystem.Result inconsistent = LinearSystem.solve(
                java.util.List.of("x + y = 1", "x + y = 2"), java.util.List.of("x", "y"));
        assertFalse(inconsistent.unique());
        assertTrue(inconsistent.note().contains("несовместна"), inconsistent.note());

        assertThrows(IllegalArgumentException.class, () -> LinearSystem.solve(
                java.util.List.of("x*y = 1"), java.util.List.of("x", "y")));
    }
    @Test
    void parametricSurfaceAndGradientDescent() {
        double plane = Numeric.integrateParametricSurface(
                Expr.var("u"), Expr.var("v"), Expr.num(0), Expr.num(1),
                0, 1, 0, 1, 80);
        assertEquals(1, plane, 1e-6);

        Expr x = Expr.parse("2*sin(u)*cos(v)");
        Expr y = Expr.parse("2*sin(u)*sin(v)");
        Expr z = Expr.parse("2*cos(u)");
        double sphere = Numeric.integrateParametricSurface(
                x, y, z, Expr.num(1), 0, Math.PI, 0, 2 * Math.PI, 100);
        assertEquals(16 * Math.PI, sphere, 0.15);

        Optimization.Result result = Optimization.gradientDescent(
                Expr.parse("(x-1)^2 + (y-2)^2"), 0, 0, 0.1, 200);
        assertEquals(1, result.x(), 1e-3);
        assertEquals(2, result.y(), 1e-3);
        assertTrue(result.value() < 1e-6, "value=" + result.value());
        assertTrue(result.path().size() > 1);
    }
    @Test
    void nonlinearSystemNewton() {
        NonlinearSystem.Result result = NonlinearSystem.solve(
                java.util.List.of("x^2 + y^2 = 4", "y = x"), "x", "y", 1, 1, 1e-10, 50);
        assertTrue(result.converged(), result.note());
        assertEquals(Math.sqrt(2), result.x(), 1e-7);
        assertEquals(Math.sqrt(2), result.y(), 1e-7);
        assertTrue(result.residual() < 1e-8);
    }
    @Test
    void masterTheoremCases() {
        Complexity.MasterResult merge = Complexity.masterTheorem(2, 2, 1);
        assertEquals(2, merge.caseNumber());
        assertTrue(merge.complexity().contains("log n"));
        Complexity.MasterResult binary = Complexity.masterTheorem(1, 2, 0);
        assertEquals(2, binary.caseNumber());
        Complexity.MasterResult leaves = Complexity.masterTheorem(4, 2, 1);
        assertEquals(1, leaves.caseNumber());
        Complexity.MasterResult root = Complexity.masterTheorem(2, 2, 2);
        assertEquals(3, root.caseNumber());
    }
    @Test
    void stokesOnParametricSurface() {
        Expr u = Expr.var("u");
        Expr v = Expr.var("v");
        VectorCalculus.StokesResult result = VectorCalculus.stokesParametric(
                new Expr.Neg(Expr.var("y")), Expr.var("x"), Expr.num(0), u, v, Expr.num(0),
                0, 1, 0, 1, 80);
        assertEquals(2, result.curlFlux(), 1e-3);
        assertEquals(result.curlFlux(), result.circulation(), 1e-3);
    }
    @Test
    void fluxThroughParametricSurface() {
        Expr u = Expr.var("u");
        Expr v = Expr.var("v");
        double planeFlux = VectorCalculus.fluxParametric(
                Expr.num(0), Expr.num(0), Expr.num(1),
                u, v, Expr.num(0), 0, 1, 0, 1, 60);
        assertEquals(1, planeFlux, 1e-6);
        double sphereFlux = VectorCalculus.fluxParametric(
                Expr.var("x"), Expr.var("y"), Expr.var("z"),
                Expr.parse("2*sin(u)*cos(v)"), Expr.parse("2*sin(u)*sin(v)"),
                Expr.parse("2*cos(u)"), 0, Math.PI, 0, 2 * Math.PI, 80);
        assertEquals(32 * Math.PI, sphereFlux, 0.2);
    }
    @Test
    void minimumSpanningTreeKruskalAndPrim() {
        double[][] graph = {
                {0, 1, 4, 0},
                {1, 0, 2, 5},
                {4, 2, 0, 1},
                {0, 5, 1, 0}
        };
        GraphAlgorithms.MstResult kruskal = GraphAlgorithms.kruskal(graph);
        assertTrue(kruskal.connected());
        assertEquals(3, kruskal.edges().size());
        assertEquals(4, kruskal.totalWeight(), 1e-9);
        GraphAlgorithms.MstResult prim = GraphAlgorithms.prim(graph, 0);
        assertEquals(kruskal.totalWeight(), prim.totalWeight(), 1e-9);
        assertEquals(3, prim.edges().size());
    }
    @Test
    void leibnizAlternatingTest() {
        Series.Leibniz alternating = Series.leibniz(Expr.parse("(-1)^n/n"), "n");
        assertTrue(alternating.applies(), alternating.detail());
        assertTrue(alternating.remainderBound() > 0);
        Series.Leibniz positive = Series.leibniz(Expr.parse("1/n"), "n");
        assertFalse(positive.applies());
    }
    @Test
    void bipartiteAndEulerianGraphProperties() {
        double[][] square = {
                {0, 1, 0, 1},
                {1, 0, 1, 0},
                {0, 1, 0, 1},
                {1, 0, 1, 0}
        };
        assertEquals(2, GraphAlgorithms.bipartition(square).size());
        GraphAlgorithms.EulerResult euler = GraphAlgorithms.eulerian(square);
        assertTrue(euler.hasCircuit());
        double[][] triangle = {
                {0, 1, 1},
                {1, 0, 1},
                {1, 1, 0}
        };
        assertTrue(GraphAlgorithms.bipartition(triangle).isEmpty());
        double[][] star = {
                {0, 1, 1, 1},
                {1, 0, 0, 0},
                {1, 0, 0, 0},
                {1, 0, 0, 0}
        };
        assertFalse(GraphAlgorithms.eulerian(star).hasPath());
    }
    @Test
    void gaussTheoremOnClosedParametricSurface() {
        Expr x = Expr.var("x");
        Expr y = Expr.var("y");
        Expr z = Expr.var("z");
        VectorCalculus.GaussResult result = VectorCalculus.gaussParametric(
                x, y, z, Expr.parse("2*sin(u)*cos(v)"), Expr.parse("2*sin(u)*sin(v)"),
                Expr.parse("2*cos(u)"), 0, Math.PI, 0, 2 * Math.PI, 40);
        assertEquals(32 * Math.PI, result.flux(), 0.5);
        assertEquals(result.flux(), result.divergenceIntegral(), 0.8);
        assertTrue(result.volume() > 0);
        VectorCalculus.GaussResult shifted = VectorCalculus.gaussParametric(
                x, y, z, Expr.parse("5 + 2*sin(u)*cos(v)"), Expr.parse("2*sin(u)*sin(v)"),
                Expr.parse("2*cos(u)"), 0, Math.PI, 0, 2 * Math.PI, 40);
        assertEquals(shifted.flux(), shifted.divergenceIntegral(), 1.5);
    }
    @Test
    void complexContourIntegral() {
        Complex integral = ComplexIntegral.contourCircle(
                Expr.parse("1/z"), Complex.ZERO, 1, 400);
        assertEquals(0, integral.re(), 1e-6);
        assertEquals(2 * Math.PI, integral.im(), 1e-3);
        Complex analytic = ComplexIntegral.contourCircle(
                Expr.parse("z^2"), Complex.ZERO, 1, 400);
        assertEquals(0, analytic.abs(), 1e-6);
        Complex residue = ComplexIntegral.residue(Expr.parse("1/z"), Complex.ZERO, 1, 400);
        assertEquals(1, residue.re(), 1e-6);
        assertEquals(0, residue.im(), 1e-6);
        assertEquals(ComplexSingularity.Kind.POLE,
                ComplexSingularity.classify(Expr.parse("1/z"), Complex.ZERO).kind());
        assertEquals(ComplexSingularity.Kind.REMOVABLE,
                ComplexSingularity.classify(Expr.parse("sin(z)/z"), Complex.ZERO).kind());
    }
    @Test
    void maximumBipartiteMatching() {
        double[][] graph = {
                {0, 1, 1, 0},
                {1, 0, 0, 1},
                {1, 0, 0, 1},
                {0, 1, 1, 0}
        };
        GraphAlgorithms.MatchingResult result = GraphAlgorithms.maximumMatching(graph);
        assertEquals(2, result.size());
        assertEquals(2, result.pairs().size());
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.maximumMatching(
                new double[][]{{0, 1, 1}, {1, 0, 1}, {1, 1, 0}}));
    }
    @Test
    void laurentCoefficientsOfSimplePole() {
        java.util.List<ComplexSeries.Coefficient> coefficients =
                ComplexSeries.laurent(Expr.parse("1/z"), Complex.ZERO, 1, -2, 2, 300);
        ComplexSeries.Coefficient minusOne = coefficients.stream()
                .filter(c -> c.order() == -1).findFirst().orElseThrow();
        assertEquals(1, minusOne.value().re(), 1e-3);
        assertEquals(0, minusOne.value().im(), 1e-3);
        ComplexSeries.Coefficient zero = coefficients.stream()
                .filter(c -> c.order() == 0).findFirst().orElseThrow();
        assertEquals(0, zero.value().abs(), 1e-3);
    }
    @Test
    void logicTruthTablesAndEquivalence() {
        Logic.TruthTable table = Logic.truthTable("p -> q");
        assertEquals(4, table.rows().size());
        assertFalse(table.tautology());
        assertTrue(Logic.equivalent("!(p & q)", "!p | !q"));
        assertTrue(Logic.truthTable("p | !p").tautology());
        assertTrue(Logic.truthTable("p & !p").contradiction());
    }

    @Test
    void karatsubaAndStrassenAgreeWithReference() {
        BigInteger a = new BigInteger("123456789012345678901234567890");
        BigInteger b = new BigInteger("987654321098765432109876543210");
        FastMath.KaratsubaResult result = FastMath.karatsuba(a, b);
        assertEquals(a.multiply(b), result.value());
        assertTrue(result.multiplications() > 0);

        double[][] left = {{1, 2, 3, 4}, {5, 6, 7, 8}, {9, 10, 11, 12}, {13, 14, 15, 16}};
        double[][] right = {{1, 0, 1, 0}, {0, 1, 0, 1}, {1, 1, 0, 0}, {0, 0, 1, 1}};
        double[][] standard = FastMath.multiplyStandard(left, right);
        assertMatrixEquals(standard, FastMath.strassen(left, right), 1e-9);
        assertMatrixEquals(standard, FastMath.winograd(left, right), 1e-9);
    }

    private void assertMatrixEquals(double[][] expected, double[][] actual, double tolerance) {
        for (int r = 0; r < expected.length; r++) {
            for (int c = 0; c < expected[0].length; c++) {
                assertEquals(expected[r][c], actual[r][c], tolerance);
            }
        }
    }

    @Test
    void hermitianFormsAndComplexArithmetic() {
        ComplexMatrix matrix = ComplexMatrix.parse("2 1+i\n1-i 3");
        assertTrue(matrix.isHermitian(1e-9));
        Complex value = matrix.quadraticForm(new Complex[]{Complex.ONE, Complex.I});
        assertTrue(value.isReal(), value.toString());
        assertArrayEquals(new double[]{1, 4}, matrix.eigenvalues2x2Hermitian(), 1e-3);
        assertEquals(new Complex(-1, 4), (new Complex(1, 2)).multiply(new Complex(1, 2)).add(new Complex(2, 0)));
    }

    @Test
    void graphTraversalAndShortestPath() {
        double[][] graph = {
                {0, 1, 4, 0},
                {1, 0, 2, 5},
                {4, 2, 0, 1},
                {0, 5, 1, 0}
        };
        assertEquals(List.of(0, 1, 2, 3), GraphAlgorithms.bfs(graph, 0));
        assertEquals(List.of(0, 1, 2, 3), GraphAlgorithms.dfs(graph, 0));
        GraphAlgorithms.DijkstraResult dijkstra = GraphAlgorithms.dijkstra(graph, 0);
        assertEquals(3, dijkstra.distance()[2], 1e-9);
        assertEquals(List.of(0, 1, 2), dijkstra.pathTo(2));
    }

    @Test
    void equationSolverHandlesLinearAndQuadratic() {
        Symbolic.SolveResult linear = Symbolic.solve("2*x + 4 = 0", "x");
        assertEquals(List.of(-2.0), linear.roots());
        Symbolic.SolveResult quadratic = Symbolic.solve("x^2 - 5*x + 6 = 0", "x");
        assertEquals(2, quadratic.roots().size());
        assertTrue(quadratic.roots().contains(2.0));
        assertTrue(quadratic.roots().contains(3.0));
    }
}
