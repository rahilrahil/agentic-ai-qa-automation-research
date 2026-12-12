package com.raheel.agenticqa.confirmatory;

import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;

/**
 * Interval and test statistics for the confirmatory analysis, implemented without external
 * dependencies so the analysis is reproducible from the artifact package alone.
 */
public final class IntervalStatistics {
    private IntervalStatistics() { }

    /** A two-sided interval; {@code lower} and {@code upper} are proportions in [0, 1]. */
    public record Interval(double lower, double upper) { }

    /** Exact (Clopper-Pearson) two-sided interval at the given confidence level. */
    public static Interval clopperPearson(int successes, int trials, double confidence) {
        if (trials <= 0) return new Interval(Double.NaN, Double.NaN);
        if (successes < 0 || successes > trials) throw new IllegalArgumentException("successes out of range");
        double alpha = 1.0 - confidence;
        double lower = successes == 0 ? 0.0
                : solve(p -> binomialUpperTail(successes, trials, p), alpha / 2.0);
        double upper = successes == trials ? 1.0
                : solve(p -> binomialCdf(successes, trials, p), alpha / 2.0);
        return new Interval(lower, upper);
    }

    /**
     * P(X >= k) increases with p; finds p where it equals target. Used for the lower limit.
     * The same bisection is used for the upper limit with P(X <= k), which decreases with p.
     */
    private static double solve(java.util.function.DoubleUnaryOperator f, double target) {
        double lo = 0.0;
        double hi = 1.0;
        boolean increasing = f.applyAsDouble(0.999999) > f.applyAsDouble(0.000001);
        for (int i = 0; i < 200; i++) {
            double mid = (lo + hi) / 2.0;
            double value = f.applyAsDouble(mid);
            if (increasing == (value < target)) lo = mid; else hi = mid;
        }
        return (lo + hi) / 2.0;
    }

    static double binomialCdf(int k, int n, double p) {
        double sum = 0.0;
        for (int i = 0; i <= k; i++) sum += pmf(i, n, p);
        return Math.min(1.0, sum);
    }

    static double binomialUpperTail(int k, int n, double p) {
        double sum = 0.0;
        for (int i = k; i <= n; i++) sum += pmf(i, n, p);
        return Math.min(1.0, sum);
    }

    private static double pmf(int k, int n, double p) {
        if (p <= 0.0) return k == 0 ? 1.0 : 0.0;
        if (p >= 1.0) return k == n ? 1.0 : 0.0;
        double logChoose = logFactorial(n) - logFactorial(k) - logFactorial(n - k);
        return Math.exp(logChoose + k * Math.log(p) + (n - k) * Math.log(1.0 - p));
    }

    private static double logFactorial(int n) {
        double sum = 0.0;
        for (int i = 2; i <= n; i++) sum += Math.log(i);
        return sum;
    }

    /**
     * Scenario-cluster percentile bootstrap: whole scenarios are resampled, because repeats of one
     * fault are not independent observations.
     *
     * @param statistic computes the statistic for a resampled list of clusters; may return NaN
     */
    public static Interval clusterBootstrap(List<List<RunRecord>> clusters,
                                            ToDoubleFunction<List<RunRecord>> statistic,
                                            int resamples, long seed, double confidence) {
        if (clusters.isEmpty()) return new Interval(Double.NaN, Double.NaN);
        Random random = new Random(seed);
        double[] values = new double[resamples];
        int valid = 0;
        for (int r = 0; r < resamples; r++) {
            java.util.ArrayList<RunRecord> sample = new java.util.ArrayList<>();
            for (int i = 0; i < clusters.size(); i++) {
                sample.addAll(clusters.get(random.nextInt(clusters.size())));
            }
            double value = statistic.applyAsDouble(sample);
            if (!Double.isNaN(value)) values[valid++] = value;
        }
        if (valid == 0) return new Interval(Double.NaN, Double.NaN);
        double[] sorted = java.util.Arrays.copyOf(values, valid);
        java.util.Arrays.sort(sorted);
        double alpha = 1.0 - confidence;
        return new Interval(sorted[(int) Math.floor((alpha / 2.0) * (valid - 1))],
                sorted[(int) Math.ceil((1.0 - alpha / 2.0) * (valid - 1))]);
    }

    /**
     * Two-sided paired sign-flip permutation test on per-scenario differences. Exact enumeration up to
     * 20 non-zero pairs, otherwise a seeded Monte Carlo with 200 000 permutations.
     *
     * @return p-value; NaN when every difference is zero or there are no pairs
     */
    public static double pairedPermutationP(double[] differences, long seed) {
        double[] nonZero = java.util.Arrays.stream(differences).filter(d -> d != 0.0).toArray();
        if (nonZero.length == 0) return Double.NaN;
        double observed = Math.abs(java.util.Arrays.stream(nonZero).sum());
        long extreme = 0;
        long total;
        if (nonZero.length <= 20) {
            total = 1L << nonZero.length;
            for (long mask = 0; mask < total; mask++) {
                double sum = 0.0;
                for (int i = 0; i < nonZero.length; i++) {
                    sum += ((mask >> i) & 1L) == 0 ? nonZero[i] : -nonZero[i];
                }
                if (Math.abs(sum) >= observed - 1e-12) extreme++;
            }
        } else {
            Random random = new Random(seed);
            total = 200_000;
            for (long t = 0; t < total; t++) {
                double sum = 0.0;
                for (double d : nonZero) sum += random.nextBoolean() ? d : -d;
                if (Math.abs(sum) >= observed - 1e-12) extreme++;
            }
        }
        return (double) extreme / (double) total;
    }

    /** Holm step-down adjustment; input order is preserved in the output. */
    public static double[] holm(double[] p) {
        int m = p.length;
        Integer[] order = new Integer[m];
        for (int i = 0; i < m; i++) order[i] = i;
        java.util.Arrays.sort(order, java.util.Comparator.comparingDouble(i -> p[i]));
        double[] adjusted = new double[m];
        double running = 0.0;
        for (int rank = 0; rank < m; rank++) {
            double value = Double.isNaN(p[order[rank]]) ? Double.NaN : (m - rank) * p[order[rank]];
            if (!Double.isNaN(value)) running = Math.max(running, Math.min(1.0, value));
            adjusted[order[rank]] = Double.isNaN(value) ? Double.NaN : running;
        }
        return adjusted;
    }
}
