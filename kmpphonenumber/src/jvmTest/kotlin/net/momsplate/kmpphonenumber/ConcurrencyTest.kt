package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.ConcurrencyWorkload
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals

class ConcurrencyTest {

    @Test
    fun concurrentUseGivesTheSameResultsAsSingleThreadedUse() {
        val expected = ConcurrencyWorkload.run(ConcurrencyWorkload.freshUtil(), 0)
        val threads = 16
        repeat(3) {
            val shared = ConcurrencyWorkload.freshUtil()
            val barrier = CyclicBarrier(threads)
            val executor = Executors.newFixedThreadPool(threads)
            try {
                val futures = (0 until threads).map { thread ->
                    executor.submit(
                        Callable {
                            barrier.await()
                            ConcurrencyWorkload.run(shared, thread * 17)
                        },
                    )
                }
                for (future in futures) assertEquals(expected, future.get())
            } finally {
                executor.shutdownNow()
            }
        }
    }
}
