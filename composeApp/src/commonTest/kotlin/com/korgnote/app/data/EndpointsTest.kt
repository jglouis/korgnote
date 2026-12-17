package com.korgnote.app.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Where the app sends its requests: the paired computer over TLS, the server on its own computer, or nowhere. */
class EndpointsTest {

    private val paired = PairedServer("s", "Laptop", listOf("192.168.1.20", "10.0.0.5"), 8443, "ab".repeat(32), "d", "t0ken")

    @Test
    fun aPairedDeviceUsesTheComputersAddressesOverTls() {
        val settings = InMemorySettingsRepository(initialPairedServer = paired)
        assertEquals(
            listOf(Endpoint("https://192.168.1.20:8443", "t0ken"), Endpoint("https://10.0.0.5:8443", "t0ken")),
            endpointsFor(settings, localServer = false),
        )
    }

    @Test
    fun aComputerThatMovedIsReachedAtItsNewAddressWithTheSamePairing() {
        val moved = paired.reachedAt(listOf("172.20.10.3", "192.168.1.20"), 9443)
        val settings = InMemorySettingsRepository(initialPairedServer = moved)
        assertEquals(
            listOf(Endpoint("https://172.20.10.3:9443", "t0ken"), Endpoint("https://192.168.1.20:9443", "t0ken")),
            endpointsFor(settings, localServer = false),
        )
        // Only where it is: the certificate to trust and who this device is there are as they were.
        assertEquals(paired, moved.copy(addresses = paired.addresses, port = paired.port))
    }

    @Test
    fun addressesAreTypedSeparatedByCommasOrSpaces() {
        assertEquals(listOf("172.20.10.3"), parseServerAddresses(" 172.20.10.3 "))
        assertEquals(listOf("172.20.10.3", "laptop.local", "fd00::1"), parseServerAddresses("172.20.10.3, laptop.local fd00::1"))
        assertEquals(listOf("10.0.0.5"), parseServerAddresses("10.0.0.5, 10.0.0.5"), "one address is tried once")
    }

    @Test
    fun whatAPasteFromABrowserBringsAroundAnAddressIsDropped() {
        assertEquals(listOf("notes.example.com"), parseServerAddresses("https://notes.example.com/"))
        assertEquals(listOf("fe80::1%wlan0"), parseServerAddresses("[fe80::1%wlan0]"))
    }

    @Test
    fun whatCannotBeAnAddressIsRefusedRatherThanSaved() {
        assertEquals(null, parseServerAddresses(""))
        assertEquals(null, parseServerAddresses(" , "))
        // A port has its own box: kept here, it would be read as part of an IPv6 address.
        assertEquals(null, parseServerAddresses("192.168.1.20:8443"))
        assertEquals(null, parseServerAddresses("192.168.1.20, lap!top"))
        assertEquals(null, parseServerAddresses("user@host"))
        assertEquals(null, parseServerAddresses("host/path"))
        assertEquals(null, parseServerAddresses("-host"))
    }

    @Test
    fun theDesktopUnpairedUsesTheServerOnItsOwnComputer() {
        val settings = InMemorySettingsRepository(initialHost = "localhost", initialPort = 8080)
        assertEquals(listOf(Endpoint("http://localhost:8080", null)), endpointsFor(settings, localServer = true))
    }

    @Test
    fun aPhoneUnpairedHasNowhereToGo() {
        val settings = InMemorySettingsRepository(initialHost = "192.168.1.20", initialPort = 8080)
        assertTrue(endpointsFor(settings, localServer = false).isEmpty(), "no request in the clear to an old address")
    }

    @Test
    fun withNowhereToGoTheAppSaysToPair() = runTest {
        var sent = 0
        val api = KtorSyncApi(HttpClient(MockEngine { sent++; respondOk() })) { emptyList() }
        val error = assertFailsWith<NotPairedException> { api.manifest() }
        assertEquals("This device is not paired with a computer yet. Pair it in Settings.", error.message)
        assertEquals(0, sent)
    }

    @Test
    fun aPairingThatCannotBeReadIsNotTheServerOnThisComputerInstead() {
        // As a desktop whose keyring would not give the key its pairing is sealed with: whatever
        // answers on this computer's port 8080 is not the computer it was paired with.
        val settings = InMemorySettingsRepository(initialHost = "localhost", initialPort = 8080, pairingUnreadable = true)
        assertTrue(endpointsFor(settings, localServer = true).isEmpty())
        settings.setPairedServer(null)
        assertEquals(listOf(Endpoint("http://localhost:8080", null)), endpointsFor(settings, localServer = true), "once forgotten, it is unpaired")
    }
}
