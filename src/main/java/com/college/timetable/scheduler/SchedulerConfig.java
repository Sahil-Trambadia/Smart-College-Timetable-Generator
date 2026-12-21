package com.college.timetable.scheduler;

/** Tunable limits and switches for the scheduler. */
public final class SchedulerConfig {
    private int maxSeconds = 60;
    private int optimizeSeconds = 3;
    // A larger search tree is needed for multiple sections with paired lab blocks and strict professor eligibility.
    private long maxNodesPerPhase = 12_000_000L;
    private boolean allowExtension = true;
    private boolean strictEligibility = true;

    /** Total wall-clock limit for the whole generation (all phases). */
    public int maxSeconds() { return maxSeconds; }
    public SchedulerConfig maxSeconds(int v) { this.maxSeconds = v; return this; }

    /** After the first valid timetable is found, keep improving the soft-constraint cost for this long. */
    public int optimizeSeconds() { return optimizeSeconds; }
    public SchedulerConfig optimizeSeconds(int v) { this.optimizeSeconds = v; return this; }

    public long maxNodesPerPhase() { return maxNodesPerPhase; }
    public SchedulerConfig maxNodesPerPhase(long v) { this.maxNodesPerPhase = v; return this; }

    /** Allow extension periods, but only after a normal-slot-only search has failed. */
    public boolean allowExtension() { return allowExtension; }
    public SchedulerConfig allowExtension(boolean v) { this.allowExtension = v; return this; }

    /**
     * true  = only professors who ranked a subject (or were manually assigned) may teach it.
     * false = professors who did not rank the subject may also be used (as the least preferred choice).
     */
    public boolean strictEligibility() { return strictEligibility; }
    public SchedulerConfig strictEligibility(boolean v) { this.strictEligibility = v; return this; }
}
