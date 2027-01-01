package com.family.kidview

import com.family.kidview.updates.ReleaseCheck
import com.family.kidview.connection.HomeConnection
import org.junit.Assert.*
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64

class OfflineAccessTest {
    private val grant = OfflineAccess(100, 200, 300, 1000, 50, 4, setOf("approved"))

    @Test fun offlinePlayDoesNotRequireDownloadsButRespectsTimeLimits() {
        val empty = grant.copy(ids = emptySet())
        assertTrue(empty.validAt(100))
        assertFalse(empty.validAt(null))
        assertFalse(empty.validAt(200))
        assertFalse(empty.copy(until = 100).validAt(100))
        assertFalse(empty.copy(horizon = 112).validAt(112))
        assertFalse(empty.copy(until = 101 + 7 * 86400).validAt(100))
    }

    @Test fun permitsOnlyApprovedUntilDeadline() {
        assertEquals(setOf("approved"), grant.validIds(grant.time(1005, 55, 4)))
        assertTrue(grant.validIds(grant.time(1100, 150, 4)).isEmpty())
        assertTrue(grant.copy(ids = emptySet()).validIds(101).isEmpty())
        assertTrue(grant.copy(horizon = 101).validIds(101).isEmpty())
    }

    @Test fun rollbackAndExpiredMonotonicTimeFailClosed() {
        assertTrue(grant.validIds(grant.time(999, 51, 4)).isEmpty())
        assertTrue(grant.validIds(grant.time(1001, 151, 4)).isEmpty())
        assertTrue(grant.validIds(grant.time(1010, 49, 4)).isEmpty())
    }

    @Test fun rebootUsesWallClockAndPreservesDeadline() {
        assertEquals(setOf("approved"), grant.validIds(grant.time(1050, 20, 5)))
        assertTrue(grant.validIds(grant.time(1101, 20, 5)).isEmpty())
    }

    @Test fun acceptsOnlyTheAuthenticatedServerAndFreshChallenge() {
        val key = "test-key".toByteArray()
        val nonce = "a".repeat(64)
        val origin = "https://home.example:8766#192.168.1.2"
        val proof = "e86bed13d01d8eca057efdf0f92e8c8b8b6f7f6f2e6573da851a3b4c29e72bff"
        assertTrue(HomeConnection.validProof(key, nonce, origin, proof))
        assertFalse(HomeConnection.validProof(key, nonce, "https://other.example", proof))
        assertFalse(HomeConnection.validProof(key, "b".repeat(64), origin, proof))
        assertFalse(HomeConnection.validProof(key, nonce, "local", proof))
    }

    @Test fun signedUpdatesRequirePinnedKeyAndOriginalPayload() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val payload = "test manifest".toByteArray()
        val signature = Signature.getInstance("SHA256withRSA").apply { initSign(pair.private); update(payload) }.sign()
        val base64 = Base64.getEncoder()
        val key = base64.encodeToString(pair.public.encoded)
        val signed = base64.encodeToString(signature)
        assertArrayEquals(payload, ReleaseCheck.verify(base64.encodeToString(payload), signed, key))
        assertThrows(IllegalArgumentException::class.java) { ReleaseCheck.verify("YQ==", signed, key) }
    }
}
