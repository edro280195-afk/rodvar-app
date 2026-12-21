package com.rodvarled.admin.ui.ads

import com.rodvarled.admin.data.remote.dto.AdChannel
import com.rodvarled.admin.data.remote.dto.AdKind
import com.rodvarled.admin.data.remote.dto.AdMedia
import com.rodvarled.admin.data.remote.dto.AdMediaSource
import com.rodvarled.admin.data.remote.dto.AdStatus
import com.rodvarled.admin.ui.components.Tone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsFormatTest {

    @Test
    fun `el contador dice cuanto queda solo en los canales con limite`() {
        assertEquals("1,234 de 2,200", counterText(1234, AdChannel.INSTAGRAM))
        assertEquals("900 de 1,500", counterText(900, AdChannel.GOOGLE))
        assertEquals("5,000 caracteres", counterText(5000, AdChannel.WHATSAPP))
    }

    @Test
    fun `solo se pasa del limite en los canales que lo tienen`() {
        assertTrue(isOverLimit(2201, AdChannel.INSTAGRAM))
        assertFalse(isOverLimit(2200, AdChannel.INSTAGRAM))
        assertFalse(isOverLimit(99999, AdChannel.WHATSAPP))
    }

    @Test
    fun `un marcador se escribe en el cursor`() {
        val edit = insertAtCursor("Precio: hoy", 8, 8, "{precio}")

        assertEquals("Precio: {precio}hoy", edit.text)
        assertEquals(16, edit.cursor)
    }

    @Test
    fun `un marcador reemplaza lo seleccionado`() {
        val edit = insertAtCursor("Solo XXXX hoy", 5, 9, "{precio}")

        assertEquals("Solo {precio} hoy", edit.text)
        assertEquals(13, edit.cursor)
    }

    @Test
    fun `el cursor fuera de rango no truena`() {
        val edit = insertAtCursor("Hola", 99, 120, "{producto}")

        assertEquals("Hola{producto}", edit.text)
        assertEquals(14, edit.cursor)
    }

    @Test
    fun `la seleccion al reves tambien funciona`() {
        assertEquals("a{x}c", insertAtCursor("abc", 2, 1, "{x}").text)
    }

    @Test
    fun `cada tipo pide lo que necesita para armar el borrador`() {
        assertFalse(canDraft(AdKind.PRODUCT, null, null, null, null))
        assertTrue(canDraft(AdKind.PRODUCT, 7, null, null, null))
        assertFalse(canDraft(AdKind.OFFER, 7, null, null, null))
        assertTrue(canDraft(AdKind.OFFER, null, null, 3, null))
        assertTrue(canDraft(AdKind.COMBO, null, 2, null, null))
        assertFalse(canDraft(AdKind.REVIEW, null, null, null, null))
        assertTrue(canDraft(AdKind.BEFORE_AFTER, null, null, null, null))
        assertTrue(canDraft(AdKind.GENERAL, null, null, null, null))
    }

    @Test
    fun `que pide elegir cada tipo`() {
        assertTrue(needsProduct(AdKind.OFFER))
        assertTrue(needsRule(AdKind.OFFER))
        assertFalse(needsRule(AdKind.PRODUCT))
        assertTrue(needsCombo(AdKind.COMBO))
        assertTrue(needsReview(AdKind.REVIEW))
        assertFalse(needsProduct(AdKind.COMBO))
        assertFalse(needsProduct(AdKind.GENERAL))
    }

    @Test
    fun `el nombre por omision usa el producto y el canal`() {
        assertEquals("Led Pro · WhatsApp", defaultTitle(AdKind.PRODUCT, AdChannel.WHATSAPP, "Led Pro"))
        assertEquals("Reseña · Facebook", defaultTitle(AdKind.REVIEW, AdChannel.FACEBOOK, null))
        assertEquals("Mensaje libre · Otro", defaultTitle(AdKind.GENERAL, AdChannel.OTHER, "  "))
    }

    @Test
    fun `cada estado tiene su siguiente paso`() {
        assertEquals("Marcar lista", nextStatusLabel(AdStatus.DRAFT))
        assertEquals("Marcar publicada", nextStatusLabel(AdStatus.READY))
        assertNull(nextStatusLabel(AdStatus.PUBLISHED))
        assertNull(nextStatusLabel(AdStatus.ARCHIVED))
        assertEquals(Tone.Green, statusTone(AdStatus.PUBLISHED))
    }

    @Test
    fun `una foto de cliente sin permiso pide confirmarlo y una del producto no`() {
        val client = AdMedia(source = AdMediaSource.GALLERY, sourceId = 1, url = "https://x/a.jpg", isClientPhoto = true)
        val product = AdMedia(source = AdMediaSource.PRODUCT_MAIN, sourceId = 1, url = "https://x/b.jpg")

        assertTrue(client.needsConsent())
        assertFalse(client.copy(clientConsent = true).needsConsent())
        assertFalse(product.needsConsent())
    }

    @Test
    fun `la llave de una foto distingue el origen y usa la direccion si no hay id`() {
        assertEquals("Galeria:4", mediaKey(AdMediaSource.GALLERY, 4, "https://x/a.jpg"))
        assertEquals("Otra:https://x/a.jpg", mediaKey(AdMediaSource.OTHER, null, "https://x/a.jpg"))
    }

    @Test
    fun `la extension sale de la direccion y si no se reconoce se adivina por el tipo`() {
        assertEquals("png", extensionFor("https://res.cloudinary.com/x/a.PNG?v=1", "Foto"))
        assertEquals("jpg", extensionFor("https://res.cloudinary.com/x/a", "Foto"))
        assertEquals("mp4", extensionFor("https://res.cloudinary.com/x/clip", "Video"))
        assertEquals("mov", extensionFor("https://x/clip.mov#t=2", "Video"))
    }

    @Test
    fun `el tipo para compartir depende de lo que se manda`() {
        assertEquals("image/*", shareMimeType(listOf("jpg", "png")))
        assertEquals("video/*", shareMimeType(listOf("mp4")))
        assertEquals("*/*", shareMimeType(listOf("jpg", "mp4")))
    }

    @Test
    fun `las sugerencias tienen nombre y color`() {
        assertEquals("Para liquidar", suggestionLabel("Liquidar"))
        assertEquals(Tone.Red, suggestionTone("PorVencer"))
        assertEquals(Tone.Green, suggestionTone("MargenAlto"))
        assertEquals("Rara", suggestionLabel("Rara"))
    }

    @Test
    fun `los avisos se cuentan en singular y plural`() {
        assertEquals("1 aviso", warningsText(1))
        assertEquals("3 avisos", warningsText(3))
    }
}
