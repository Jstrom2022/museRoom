package io.github.muserooms.muse.protocol

import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.interfaces.ECPrivateKey

class PairingV5CompatTest {

    @Test
    fun softwareEcdhMatchesJcaEcdh() {
        val alice = PairingV5.generateP256KeyPair()
        val bob = PairingV5.generateP256KeyPair()
        val alicePub = PairingV5.encodeUncompressedP256PublicKey(alice.public)
        val bobPub = PairingV5.encodeUncompressedP256PublicKey(bob.public)

        val jcaAlice = PairingV5.computeP256Ecdh(alice.private, bobPub)
        val jcaBob = PairingV5.computeP256Ecdh(bob.private, alicePub)
        val swAlice = PairingV5.computeP256EcdhSoftware((alice.private as ECPrivateKey).s, bobPub)
        val swBob = PairingV5.computeP256EcdhSoftware((bob.private as ECPrivateKey).s, alicePub)

        assertEquals(32, jcaAlice.size)
        assertArrayEquals(jcaAlice, jcaBob)
        assertArrayEquals(jcaAlice, swAlice)
        assertArrayEquals(jcaBob, swBob)
    }

    @Test
    fun unsignedCounterAadFormattingMatchesUnsigned64Bit() {
        val highBit = Long.MIN_VALUE // 2^63 = 9223372036854775808
        val aad = PairingV5.recordAad("sid", PairingV5.DIRECTION_FROM_DEVICE, highBit).decodeToString()
        assertEquals("${PairingV5.RECORD_LABEL}|sid|d2m|9223372036854775808", aad)
    }

    @Test
    fun pairingV5HandshakeAndEncryptedRoundTripWorkWithoutAlgorithmParametersEc() {
        val mobileKp = PairingV5.generateP256KeyPair()
        val mobilePub = PairingV5.encodeUncompressedP256PublicKey(mobileKp.public)
        val mobileNonce = ByteArray(PairingV5.NONCE_BYTES) { (it + 1).toByte() }
        val session = PairingSession(
            nodeId = "gadget-87af9b",
            deviceId = "hatch-link:02:11:22:87:af:9b",
            mac = "02:11:22:87:af:9b",
            firmwareVersion = "0.2.0",
            sdkToken = "tok-test",
        )

        val hello = JSONObject()
            .put("action", "pairing_client_hello")
            .put("version", PairingV5.PAIRING_VERSION)
            .put("pairing_auth", PairingV5.AUTH_COMMUNITY)
            .put("pairing_policy", PairingV5.POLICY_APP)
            .put("mobile_pub", PairingV5.b64UrlEncode(mobilePub))
            .put("mobile_nonce", PairingV5.b64UrlEncode(mobileNonce))

        val ready = session.handleHello(hello)
        assertEquals("pairing_ready", ready.getString("type"))

        val devicePub = PairingV5.b64UrlDecode(ready.getString("device_pub"))
        val deviceNonce = PairingV5.b64UrlDecode(ready.getString("device_nonce"))
        val transcriptHash = PairingV5.b64UrlDecode(ready.getString("transcript_hash"))
        val sessionIdB64 = ready.getString("session_id")
        val shared = PairingV5.computeP256Ecdh(mobileKp.private, devicePub)
        val keys = PairingV5.deriveSessionKeys(shared, mobileNonce, deviceNonce, transcriptHash)

        val finishedPlain = JSONObject().put("action", "pairing_client_finished").toString()
        val (ct, tag) = PairingV5.aesGcmEncrypt(
            keys.mobileTxKey,
            PairingV5.recordNonce(PairingV5.DIRECTION_TO_DEVICE, 0L),
            finishedPlain.toByteArray(Charsets.UTF_8),
            PairingV5.recordAad(sessionIdB64, PairingV5.DIRECTION_TO_DEVICE, 0L),
        )
        val envelope = JSONObject()
            .put("action", "pairing_encrypted")
            .put("session_id", sessionIdB64)
            .put("counter", "0")
            .put("ciphertext", PairingV5.b64UrlEncode(ct))
            .put("tag", PairingV5.b64UrlEncode(tag))

        val decrypted = JSONObject(session.decrypt(envelope))
        val gen = session.handleClientFinished(decrypted)
        assertTrue(gen > 0)
        assertTrue(session.confirmed)
    }
}
