package com.rodvarled.admin.ui.dashboard

import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FeaturedAppointmentTest {

    private val now = LocalDateTime.of(2026, 12, 7, 12, 0)

    private fun appointment(id: Int, date: String?, time: String?, status: String = "Confirmada") = AppointmentSummary(
        id = id,
        customerName = "Cliente $id",
        customerPhone = "8112345678",
        requestedDate = date,
        requestedTime = time,
        status = status,
        source = "Local"
    )

    @Test
    fun `elige la cita mas proxima que todavia no pasa`() {
        val result = pickFeaturedAppointment(
            listOf(
                appointment(1, "2026-12-08", "09:00:00"),
                appointment(2, "2026-12-07", "17:00:00"),
                appointment(3, "2026-12-07", "13:00:00", status = "Pendiente")
            ),
            now
        )
        assertEquals(3, result?.appointment?.id)
        assertFalse(result!!.isOverdue)
    }

    @Test
    fun `una cita sigue siendo la siguiente hasta dos horas despues`() {
        val result = pickFeaturedAppointment(
            listOf(appointment(1, "2026-12-07", "11:00:00"), appointment(2, "2026-12-07", "17:00:00")),
            now
        )
        assertEquals(1, result?.appointment?.id)
    }

    @Test
    fun `si ya no queda nada por delante recuerda la que quedo sin cerrar`() {
        val result = pickFeaturedAppointment(listOf(appointment(1, "2026-12-07", "08:00:00")), now)
        assertEquals(1, result?.appointment?.id)
        assertTrue(result!!.isOverdue)
    }

    @Test
    fun `ignora instaladas, canceladas, dias pasados y citas sin fecha`() {
        val result = pickFeaturedAppointment(
            listOf(
                appointment(1, "2026-12-07", "13:00:00", status = "Instalada"),
                appointment(2, "2026-12-07", "14:00:00", status = "Cancelada"),
                appointment(3, "2026-12-06", "10:00:00"),
                appointment(4, null, null, status = "Pendiente")
            ),
            now
        )
        assertNull(result)
    }
}
