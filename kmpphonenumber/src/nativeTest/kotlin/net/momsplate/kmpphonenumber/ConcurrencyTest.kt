package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.ConcurrencyWorkload
import kotlin.native.concurrent.ObsoleteWorkersApi
import kotlin.native.concurrent.TransferMode
import kotlin.native.concurrent.Worker
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ObsoleteWorkersApi::class)
class ConcurrencyTest {

    @Test
    fun concurrentUseGivesTheSameResultsAsSingleThreadedUse() {
        val expected = ConcurrencyWorkload.run(ConcurrencyWorkload.freshUtil(), 0)
        val shared = ConcurrencyWorkload.freshUtil()
        val workers = List(8) { Worker.start() }
        try {
            val futures = workers.mapIndexed { index, worker ->
                worker.execute(TransferMode.SAFE, { shared to index * 17 }) { (util, offset) -> ConcurrencyWorkload.run(util, offset) }
            }
            for (future in futures) assertEquals(expected, future.result)
        } finally {
            workers.forEach { it.requestTermination().result }
        }
    }
}
