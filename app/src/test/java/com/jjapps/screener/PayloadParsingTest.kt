package com.jjapps.screener

import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.ScreenerJson
import com.jjapps.screener.data.model.StatusResponseDto
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadParsingTest {

    private fun readResource(name: String): String {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream(name)) {
            "Missing test resource: $name"
        }
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    @Test
    fun `parses full app json fixture without losing profiles or structures`() {
        val payload = ScreenerJson.decodeFromString<AppPayloadDto>(readResource("app.json"))

        assertEquals(1, payload.version)
        assertNull(payload.detalle)

        val corto = assertNotNull(payload.corto).let { payload.corto!! }
        val largo = assertNotNull(payload.largo).let { payload.largo!! }

        assertEquals("Mensual corto", corto.titulo)
        assertEquals("Mensual largo", largo.titulo)
        assertEquals(6, corto.estructuras.size)
        assertEquals(6, largo.estructuras.size)

        assertEquals(
            listOf(
                "put_credit" to 0,
                "call_credit" to 2,
                "long_strangle" to 2,
                "call_debit" to 0,
                "put_debit" to 2,
                "calendar" to 8,
            ),
            largo.estructuras.map { it.clave to it.n },
        )
        assertTrue(largo.frescura.mostrarAviso)
        assertEquals(
            "Sesión cerrada · los datos son del cierre del 2026-12-01",
            largo.frescura.texto,
        )
        assertTrue(largo.estructuras.all { it.aviso.isNotBlank() })
    }

    @Test
    fun `qqq in largo call_credit preserves exact eight literal rows`() {
        val payload = ScreenerJson.decodeFromString<AppPayloadDto>(readResource("app.json"))
        val callCredit = payload.largo!!.estructuras.first { it.clave == "call_credit" }
        val qqq = callCredit.items.first { it.simbolo == "QQQ" }

        assertEquals("paper", qqq.tag)
        assertEquals(
            listOf(
                "Vencimiento" to "2027-01-15 · 45 d",
                "Patas" to "715,00 / 725,00",
                "Delta" to "19,7%",
                "Créd./Déb." to "1,75",
                "BPR" to "825 $",
                "POP" to "82,3%",
                "EV/BPR" to "2,74%",
                "IV−HV" to "-22,4",
            ),
            qqq.filas.map { it.etiqueta to it.texto },
        )
    }

    @Test
    fun `amd in largo calendar preserves exact filas and detalle with dashes and term structure`() {
        val payload = ScreenerJson.decodeFromString<AppPayloadDto>(readResource("app.json"))
        val calendar = payload.largo!!.estructuras.first { it.clave == "calendar" }
        assertEquals(8, calendar.items.size)

        val amd = calendar.items.first { it.simbolo == "AMD" }
        assertEquals("live", amd.tag)
        assertEquals(
            listOf(
                "Vencimiento" to "2026-12-18 → 2027-01-15 · 17 → 45 d",
                "Patas" to "460,00 ATM",
                "Delta" to "—",
                "Créd./Déb." to "-13,90",
                "BPR" to "1.390 $",
                "POP" to "—",
                "EV/BPR" to "—",
                "IV−HV" to "-52,5",
            ),
            amd.filas.map { it.etiqueta to it.texto },
        )

        val detailLabels = amd.detalle.map { it.etiqueta }
        assertTrue(detailLabels.contains("Vencimiento atrás"))
        assertTrue(detailLabels.contains("Estructura temporal"))
    }

    @Test
    fun `preserves exact array order for structures and items`() {
        val payload = ScreenerJson.decodeFromString<AppPayloadDto>(readResource("app.json"))
        val largo = payload.largo!!

        assertEquals(
            listOf(
                "put_credit",
                "call_credit",
                "long_strangle",
                "call_debit",
                "put_debit",
                "calendar",
            ),
            largo.estructuras.map { it.clave },
        )

        val calendar = largo.estructuras.last()
        assertEquals(calendar.n, calendar.items.size)
        assertEquals("AMD", calendar.items.first().simbolo)
    }

    @Test(expected = SerializationException::class)
    fun `missing root version throws SerializationException`() {
        val invalid = """{"generado":"2026-12-02T05:48:03+00:00","largo":null,"corto":null,"detalle":"sin version"}"""
        ScreenerJson.decodeFromString<AppPayloadDto>(invalid)
    }

    @Test
    fun `parses status json fixture`() {
        val status = ScreenerJson.decodeFromString<StatusResponseDto>(readResource("status.json"))
        assertEquals("idle", status.estado)
        assertEquals(300, status.minGapS)
        assertEquals(14, status.largo?.n)
        assertEquals(16, status.corto?.n)
    }
}
