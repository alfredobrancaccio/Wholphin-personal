package com.github.damontecres.wholphin.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.api.seerr.SeerrApiClient
import com.github.damontecres.wholphin.api.seerr.model.User
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.data.model.SeerrAuthMethod
import com.github.damontecres.wholphin.data.model.SeerrServer
import com.github.damontecres.wholphin.data.model.SeerrServerUsers
import com.github.damontecres.wholphin.data.model.SeerrUser
import com.github.damontecres.wholphin.services.SeerrApi
import com.github.damontecres.wholphin.services.SeerrServerRepository
import com.github.damontecres.wholphin.services.seerrLogin
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.UnrecoverableKeyException
import java.security.cert.Certificate
import java.security.spec.AlgorithmParameterSpec
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What was saved before the credentials were encrypted, what is encrypted & what can no longer be read */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CredentialsTest {
    private lateinit var database: AppDatabase
    private val server = JellyfinServer(UUID(1, 1), "Prova", "http://server.invalid", null)

    @Before
    fun setUp() {
        FakeKeys.clear()
        Security.addProvider(FakeKeyProvider())
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        database.serverDao().addOrUpdateServer(server)
    }

    @After
    fun tearDown() {
        database.close()
        Security.removeProvider("AndroidKeyStore")
    }

    private fun save(token: EncryptedString?) =
        database.serverDao().addOrUpdateUser(
            JellyfinUser(id = UUID(2, 1), name = "Anna", serverId = server.id, accessToken = token, pin = "UDLR"),
        )

    private fun setRaw(token: String) = database.openHelper.writableDatabase.execSQL("UPDATE users SET accessToken = ?", arrayOf(token))

    private fun raw(): String =
        database.openHelper.writableDatabase.query("SELECT accessToken FROM users").use {
            it.moveToFirst()
            it.getString(0)
        }

    private fun user() =
        database
            .serverDao()
            .getServer(server.id)!!
            .users
            .single()

    @Test
    fun aTokenSavedInClearIsReadAndSavedAgainEncrypted() {
        save(null)
        setRaw("prova-123")
        val user = user()
        assertEquals("prova-123", user.accessToken?.decrypted)

        // As at the update
        database.serverDao().addOrUpdateUser(user)
        assertTrue(raw().startsWith(ENCRYPTED_PREFIX) && "prova-123" !in raw())
        assertEquals("prova-123", user().accessToken?.decrypted)
        assertEquals("UDLR", user().pin)
    }

    @Test
    fun aPinSavedInClearIsEncryptedAndStillOpensTheProfile() =
        runBlocking {
            save(null)
            assertTrue(pinMatches(user().pin, "UDLR"))
            val repository =
                ServerRepository(
                    ApplicationProvider.getApplicationContext(),
                    mockk(),
                    database.serverDao(),
                    mockk(),
                    Dispatchers.Unconfined,
                    mockk(),
                )
            repository.encryptStoredPins()
            val saved = user().pin!!
            assertTrue(saved.startsWith(ENCRYPTED_PREFIX) && "UDLR" !in saved)
            assertTrue(pinMatches(saved, "UDLR"))
            assertFalse(pinMatches(saved, "UDLL"))
            repository.encryptStoredPins()
            assertEquals(saved, user().pin)

            repository.updateUserAuth(user(), "1234", false)
            assertTrue(user().pin!!.startsWith(ENCRYPTED_PREFIX) && pinMatches(user().pin, "1234"))

            // With the key lost the profile stays protected & no PIN opens it
            FakeKeys.clear()
            assertTrue(user().hasPin)
            assertFalse(pinMatches(user().pin, "1234"))
        }

    @Test
    fun afterFiveWrongPinsThereIsAWaitWhichGrowsAndLasts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var now = 1_000_000L

        // A new one each time, as after a restart of the app
        fun type(pin: String): PinResult {
            val asking = PinAsking(context, 7) { now }
            return (1..pin.length).map { asking.check("123456", pin.take(it)) }.last()
        }
        repeat(4) { assertEquals(PinResult.NotYet, type("0000")) }
        // The right one, longer than the shortest, can still be finished at the fifth asking
        assertEquals(PinResult.Right, type("123456"))
        repeat(5) { assertEquals(PinResult.NotYet, type("0000")) }
        assertEquals(PinResult.Wait(30.seconds), type("123456"))
        now += 30_000
        assertEquals(PinResult.NotYet, type("0000"))
        assertEquals(PinResult.Wait(60.seconds), type("1"))
        // The clock moved back does not make it longer
        now -= 500_000
        assertEquals(PinResult.Wait(60.seconds), type("1"))
        now += 600_000
        assertEquals(PinResult.Right, type("123456"))
        assertEquals(PinResult.NotYet, type("0000"))
        assertEquals(15.minutes, pinWait(40))
    }

    @Test
    fun anEncryptedTokenIsNotEncryptedTwice() {
        save(EncryptedString.of("prova-123"))
        val before = raw()
        database.serverDao().addOrUpdateUser(user())
        assertEquals(before, raw())
        assertEquals("prova-123", user().accessToken?.decrypted)
    }

    @Test
    fun aTokenWhichCannotBeReadIsNoTokenAndLoggingInAgainWorks() {
        save(EncryptedString.of("prova-123"))
        // Another device, a key deleted & one which cannot be read, then something which was never encrypted
        val losses =
            listOf<() -> Unit>(
                { FakeKeys.clear() },
                { FakeKeys.unreadable = true },
                { setRaw(ENCRYPTED_PREFIX + "x") },
            )
        for (lose in losses) {
            lose()
            val user = user()
            assertNotNull(user.accessToken)
            assertNull(user.accessToken?.decrypted)

            save(EncryptedString.of("nuovo"))
            assertEquals("nuovo", user().accessToken?.decrypted)
        }
    }

    @Test
    fun atTheFirstStartEveryThreadUsesTheSameKey() {
        val threads = 8
        val pool = Executors.newFixedThreadPool(threads)
        repeat(20) {
            FakeKeys.clear()
            val barrier = CyclicBarrier(threads)
            val tokens =
                List(threads) { number ->
                    pool.submit<EncryptedString> {
                        barrier.await()
                        EncryptedString.of("t$number")
                    }
                }.map { it.get() }
            assertEquals(List(threads) { "t$it" }, tokens.map { it.decrypted })
        }
        pool.shutdown()
    }

    @Test
    fun seerrIsGivenThePasswordWhichWasTypedAndItIsKeptEncrypted() =
        runBlocking {
            mockkStatic(::seerrLogin)
            try {
                val saved = slot<SeerrUser>()
                val dao = mockk<SeerrServerDao>(relaxed = true)
                coEvery { dao.getServer(any<String>()) } returns
                    SeerrServerUsers(SeerrServer(id = 1, url = "http://seerr.invalid"), emptyList())
                coEvery { dao.addUser(capture(saved)) } returns 1L
                val servers = mockk<ServerRepository>(relaxed = true)
                every { servers.currentUser } returns
                    JellyfinUser(id = UUID(2, 1), name = "Anna", serverId = server.id, accessToken = null)
                val api = mockk<SeerrApi>(relaxed = true)
                val client = mockk<SeerrApiClient>(relaxed = true)
                every { api.api } returns client
                coEvery { seerrLogin(any(), any(), any(), any()) } returns mockk<User>(relaxed = true)

                SeerrServerRepository(api, dao, servers, mockk(relaxed = true))
                    .addAndChangeServer("http://seerr.invalid", SeerrAuthMethod.LOCAL, "anna", "segreta$1")

                coVerify { seerrLogin(client, SeerrAuthMethod.LOCAL, "anna", "segreta$1") }
                assertTrue(
                    saved.captured.password!!
                        .encrypted
                        .startsWith(ENCRYPTED_PREFIX),
                )
                assertEquals("segreta$1", saved.captured.password!!.decrypted)
            } finally {
                unmockkStatic(::seerrLogin)
            }
        }
}

/** The keys of the device: there is no Android key store in the tests */
private object FakeKeys {
    val keys = ConcurrentHashMap<String, SecretKey>()

    @Volatile
    var unreadable = false

    fun clear() {
        keys.clear()
        unreadable = false
    }
}

private class FakeKeyProvider : Provider("AndroidKeyStore", 1.0, "test") {
    init {
        put("KeyStore.AndroidKeyStore", FakeKeyStore::class.java.name)
        put("KeyGenerator.AES", FakeKeyGenerator::class.java.name)
    }
}

class FakeKeyGenerator : KeyGeneratorSpi() {
    private lateinit var alias: String

    override fun engineInit(random: SecureRandom?) = Unit

    override fun engineInit(
        params: AlgorithmParameterSpec?,
        random: SecureRandom?,
    ) {
        alias = (params as KeyGenParameterSpec).keystoreAlias
    }

    override fun engineInit(
        keysize: Int,
        random: SecureRandom?,
    ) = Unit

    override fun engineGenerateKey(): SecretKey =
        SecretKeySpec(ByteArray(32).also { SecureRandom().nextBytes(it) }, "AES").also { FakeKeys.keys[alias] = it }
}

class FakeKeyStore : KeyStoreSpi() {
    override fun engineGetKey(
        alias: String,
        password: CharArray?,
    ): Key? = if (FakeKeys.unreadable) throw UnrecoverableKeyException("lost") else FakeKeys.keys[alias]

    override fun engineDeleteEntry(alias: String) {
        FakeKeys.keys.remove(alias)
        FakeKeys.unreadable = false
    }

    override fun engineLoad(
        stream: InputStream?,
        password: CharArray?,
    ) = Unit

    override fun engineContainsAlias(alias: String) = FakeKeys.keys.containsKey(alias)

    override fun engineAliases(): Enumeration<String> = Collections.enumeration(FakeKeys.keys.keys)

    override fun engineSize() = FakeKeys.keys.size

    override fun engineIsKeyEntry(alias: String) = FakeKeys.keys.containsKey(alias)

    override fun engineIsCertificateEntry(alias: String) = false

    override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null

    override fun engineGetCertificate(alias: String): Certificate? = null

    override fun engineGetCertificateAlias(cert: Certificate): String? = null

    override fun engineGetCreationDate(alias: String) = Date()

    override fun engineSetKeyEntry(
        alias: String,
        key: Key,
        password: CharArray?,
        chain: Array<out Certificate>?,
    ) = Unit

    override fun engineSetKeyEntry(
        alias: String,
        key: ByteArray,
        chain: Array<out Certificate>?,
    ) = Unit

    override fun engineSetCertificateEntry(
        alias: String,
        cert: Certificate,
    ) = Unit

    override fun engineStore(
        stream: OutputStream?,
        password: CharArray?,
    ) = Unit
}
