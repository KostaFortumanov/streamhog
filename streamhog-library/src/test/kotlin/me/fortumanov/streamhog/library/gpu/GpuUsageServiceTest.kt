package me.fortumanov.streamhog.library.gpu

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import me.fortumanov.streamhog.library.domain.api.GpuUsageResponse
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify

class GpuUsageServiceTest : FunSpec({

    fun gpu(id: String) = GpuUsageResponse(id, 10, null, null, null, null)

    fun provider(available: Boolean, vararg gpus: GpuUsageResponse): GpuUsageProvider {
        val provider = mock(GpuUsageProvider::class.java)
        `when`(provider.name).thenReturn("Test")
        `when`(provider.isAvailable()).thenReturn(available)
        `when`(provider.findUsage()).thenReturn(gpus.toList())
        return provider
    }

    test("should combine the available providers and detect them once") {
        val amd = provider(true, gpu("card0"))
        val intel = provider(true, gpu("card1"))
        val missing = provider(false, gpu("card2"))
        val service = GpuUsageService(listOf(amd, intel, missing))

        repeat(2) { service.findUsage().map { it.id } shouldContainExactly listOf("card0", "card1") }
        verify(amd, times(1)).isAvailable()
        verify(missing, never()).findUsage()
    }

    test("should keep the other gpus when a provider fails") {
        val undetectable = provider(true)
        `when`(undetectable.isAvailable()).thenThrow(IllegalStateException("broken"))
        val unreadable = provider(true)
        `when`(unreadable.findUsage()).thenThrow(IllegalStateException("broken"))

        GpuUsageService(listOf(undetectable, unreadable, provider(true, gpu("card0"))))
            .findUsage().map { it.id } shouldContainExactly listOf("card0")
    }
})
