package no.nav.familie.ef.iverksett.brukernotifikasjon

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import no.nav.familie.ef.iverksett.featuretoggle.FeatureToggleService
import no.nav.familie.ef.iverksett.infrastruktur.transformer.toDomain
import no.nav.familie.ef.iverksett.iverksetting.IverksettingRepository
import no.nav.familie.ef.iverksett.lagIverksett
import no.nav.familie.ef.iverksett.util.opprettIverksettDto
import no.nav.familie.kontrakter.ef.felles.BehandlingÅrsak
import no.nav.familie.prosessering.domene.Task
import no.nav.familie.prosessering.internal.TaskService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.util.Optional
import java.util.UUID

class SendBrukernotifikasjonVedGOmregningTaskTest {
    private val iverksettingRepository = mockk<IverksettingRepository>()
    private val brukernotifikasjonKafkaProducer = mockk<BrukernotifikasjonKafkaProducer>()
    private val taskService = mockk<TaskService>()
    private val featureToggleService = mockk<FeatureToggleService>()
    private val task =
        SendBrukernotifikasjonVedGOmregningTask(
            brukernotifikasjonKafkaProducer = brukernotifikasjonKafkaProducer,
            iverksettingRepository = iverksettingRepository,
            taskService = taskService,
            featureToggleService = featureToggleService,
        )

    @BeforeEach
    internal fun setUp() {
        every { iverksettingRepository.findById(any()) }
            .returns(
                Optional.of(
                    lagIverksett(
                        opprettIverksettDto(behandlingId = UUID.randomUUID(), behandlingÅrsak = BehandlingÅrsak.G_OMREGNING).toDomain(),
                    ),
                ),
            )
        every { brukernotifikasjonKafkaProducer.lagMelding(any()) } returns "test-tekst"
        every { brukernotifikasjonKafkaProducer.sendBeskjedTilBruker(any(), any(), any(), any()) } just runs
    }

    @Nested
    inner class DoTaskTest {
        @Test
        fun `doTask - skal publisere vedtak til kafka`() {
            every { featureToggleService.isEnabled(any()) } returns true
            task.doTask(Task(SendBrukernotifikasjonVedGOmregningTask.TYPE, UUID.randomUUID().toString()))
            verify(exactly = 1) { brukernotifikasjonKafkaProducer.sendBeskjedTilBruker(any(), any(), any(), any()) }
        }
    }
}
