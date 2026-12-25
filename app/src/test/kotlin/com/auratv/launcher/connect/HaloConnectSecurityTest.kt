package com.auratv.launcher.connect

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HaloConnectSecurityTest {

    @Test
    fun isAllowedLocalHost_acceptsPrivateAndLocalHosts_rejectsPublicHosts() {
        assertTrue(HaloConnectAuthManager.isAllowedLocalHost("192.168.1.50:8765"))
        assertTrue(HaloConnectAuthManager.isAllowedLocalHost("10.0.0.12:8765"))
        assertTrue(HaloConnectAuthManager.isAllowedLocalHost("172.16.5.4:8765"))
        assertTrue(HaloConnectAuthManager.isAllowedLocalHost("localhost:8765"))
        assertTrue(HaloConnectAuthManager.isAllowedLocalHost("halodeck.local:8765"))

        assertFalse(HaloConnectAuthManager.isAllowedLocalHost("evil.com"))
        assertFalse(HaloConnectAuthManager.isAllowedLocalHost("8.8.8.8:8765"))
        assertFalse(HaloConnectAuthManager.isAllowedLocalHost(null))
        assertFalse(HaloConnectAuthManager.isAllowedLocalHost(""))
    }

    @Test
    fun isValidImageMagic_acceptsJpegPngWebp_rejectsMaliciousPayloads() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0)
        val webp = "RIFF1234WEBP".toByteArray()
        val htmlScript = "<script>alert(1)</script>".toByteArray()

        assertTrue(HaloConnectServer.isValidImageMagic(jpeg))
        assertTrue(HaloConnectServer.isValidImageMagic(png))
        assertTrue(HaloConnectServer.isValidImageMagic(webp))

        assertFalse(HaloConnectServer.isValidImageMagic(htmlScript))
        assertFalse(HaloConnectServer.isValidImageMagic(byteArrayOf(1, 2, 3)))
    }
}
