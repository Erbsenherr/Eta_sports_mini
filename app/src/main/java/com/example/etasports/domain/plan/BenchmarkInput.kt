package com.example.etasports.domain.plan

/**
 * A test result as it is entered: the value (the left side's, for an exercise
 * tested by side), the right side's or -1, the band of a pull-up test, and the
 * stage of a squat test.
 */
data class BenchmarkInput(
    val value: Int,
    val right: Int = -1,
    val band: BandSetup = BandSetup.NONE,
    val level: Int = 0,
)
