package com.example.consenzy.session

import `in`.onfinance.consent.core.ActingAs
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** "Session server" mode against a fake session server: the app's side of the POST /session and /consent-check contract. */
class SessionServerBackendTest {
    private lateinit var server: MockWebServer
    private lateinit var backend: SessionServerBackend

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        backend = SessionServerBackend(server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun json(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    private fun sessionJson(token: String, actingAs: String = "data_principal") = """
        {"token":"$token","session_id":"s1","principal_id":"p1","expires_at":"2026-10-27T10:15:00.000Z",
         "acting_as":"$actingAs","capabilities":["consents:write","requests:read","requests:write"],
         "application_id":null,"base_url":"${server.url("/").toString().trimEnd('/')}","mode":"demo"}
    """.trimIndent()

    @Test
    fun `mints a session as guardian and parses the response`(): Unit = runBlocking {
        server.enqueue(json(sessionJson("cps_demo_one", "guardian")))
        val minted = backend.mintSession("CUST-DEMO-CHILD-7", ActingAs.GUARDIAN)
        assertEquals("cps_demo_one", minted.token)
        assertEquals("guardian", minted.actingAs)
        assertEquals(3, minted.capabilities.size)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/session", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("CUST-DEMO-CHILD-7", body["external_ref"]!!.jsonPrimitive.content)
        assertEquals("guardian", body["acting_as"]!!.jsonPrimitive.content)
        assertEquals(null, request.getHeader("Authorization")) // the app sends no org key
    }

    @Test
    fun `consent check parses ConsentCheckOut`(): Unit = runBlocking {
        server.enqueue(json("""{"allowed":true,"basis":"consent","consent_id":"c1","ledger_event_id":42,"ledger_hash":"abc","expires_at":null}"""))
        val check = backend.consentCheck("CUST-DEMO-0001", "marketing")
        assertTrue(check.allowed)
        assertEquals("c1", check.consentId)
        assertEquals(42L, check.ledgerEventId)
        assertEquals("/consent-check", server.takeRequest().path)

        server.enqueue(json("""{"allowed":false,"basis":null,"consent_id":null,"ledger_event_id":null,"ledger_hash":null,"expires_at":null}"""))
        assertFalse(backend.consentCheck("CUST-DEMO-0001", "marketing").allowed)
    }

    @Test
    fun `organization parses slug, name and re_type, keeping the org path prefix`(): Unit = runBlocking {
        val perOrg = SessionServerBackend(server.url("/o/onfi-demo-nbfc/").toString())
        server.enqueue(json("""{"slug":"onfi-demo-nbfc","name":"OnFi Demo Finance","re_type":"NBFC"}"""))
        val org = perOrg.organization()
        assertEquals(Organization("onfi-demo-nbfc", "OnFi Demo Finance", "NBFC"), org)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/o/onfi-demo-nbfc/organization", request.path)

        server.enqueue(json("""{"slug":"default","name":"Consenzy organisation","re_type":null}"""))
        assertEquals(null, backend.organization().reType)
        assertEquals("/organization", server.takeRequest().path)
    }

    @Test
    fun `organization fails with a BackendException the app can fall back from`(): Unit = runBlocking {
        server.enqueue(json("""{"detail":"not found"}""", code = 404))
        try {
            backend.organization()
            fail("expected BackendException")
        } catch (e: BackendException) {
            assertEquals(404, e.status)
        }
    }

    @Test
    fun `demo customers keep the org path prefix too`(): Unit = runBlocking {
        val perOrg = SessionServerBackend(server.url("/o/onfi-demo-bank").toString())
        server.enqueue(json("""[{"external_ref":"CUST-DEMO-0001","label":"Asha (adult customer) · OnFi Demo Bank","acts_through_guardian":false}]"""))
        assertEquals("CUST-DEMO-0001", perOrg.demoCustomers().single().externalRef)
        assertEquals("/o/onfi-demo-bank/demo-customers", server.takeRequest().path)
    }

    @Test
    fun `signup posts the details under the org path prefix and returns the new customer`(): Unit = runBlocking {
        val perOrg = SessionServerBackend(server.url("/o/onfi-demo-bank").toString())
        assertTrue(perOrg.supportsSignUp)
        server.enqueue(
            json("""{"external_ref":"CUST-7KQ2M9XA","label":"Asha Verma (new customer) · OnFi Demo Bank","acts_through_guardian":false}""", code = 201),
        )
        val created = perOrg.signUp(SignUpRequest(fullName = "Asha Verma", phone = "9812345678", email = null, preferredLanguage = "hi"))
        assertEquals(DemoCustomer("CUST-7KQ2M9XA", "Asha Verma (new customer) · OnFi Demo Bank", actsThroughGuardian = false), created)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/o/onfi-demo-bank/signup", request.path)
        assertTrue(request.getHeader("Content-Type")!!.startsWith("application/json"))
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals(setOf("full_name", "phone", "preferred_language"), body.keys) // no email when there is none
        assertEquals("Asha Verma", body["full_name"]!!.jsonPrimitive.content)
        assertEquals("9812345678", body["phone"]!!.jsonPrimitive.content)
        assertEquals("hi", body["preferred_language"]!!.jsonPrimitive.content)

        server.enqueue(json("""{"external_ref":"CUST-AB12CD34","label":"Ravi Kumar (new customer)","acts_through_guardian":false}""", code = 201))
        perOrg.signUp(SignUpRequest(fullName = "Ravi Kumar", phone = "9123456780", email = "ravi@example.test", preferredLanguage = "en"))
        val second = Json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertEquals("ravi@example.test", second["email"]!!.jsonPrimitive.content)
        assertEquals("en", second["preferred_language"]!!.jsonPrimitive.content)
    }

    @Test
    fun `signup refusals carry the server's plain detail`(): Unit = runBlocking {
        listOf(
            422 to "Enter a 10-digit Indian mobile number.",
            429 to "too many new accounts on this server; restart it or raise MAX_SIGNUPS",
            502 to "this server's key cannot create customers (it needs config:write)",
        ).forEach { (code, detail) ->
            server.enqueue(json("""{"detail":"$detail"}""", code = code))
            try {
                backend.signUp(SignUpRequest(fullName = "Asha Verma", phone = "9812345678", preferredLanguage = "en"))
                fail("expected BackendException for $code")
            } catch (e: BackendException) {
                assertEquals(code, e.status)
                assertEquals(detail, e.message)
            }
            assertEquals("/signup", server.takeRequest().path)
        }
    }

    @Test
    fun `errors carry the server's detail`(): Unit = runBlocking {
        server.enqueue(json("""{"detail":"unknown customer"}""", code = 403))
        try {
            backend.mintSession("SOMEONE-ELSE")
            fail("expected BackendException")
        } catch (e: BackendException) {
            assertEquals(403, e.status)
            assertEquals("unknown customer", e.message)
        }
    }

    @Test
    fun `the SDK uses the minted token against the returned base_url, and a 401 mints a fresh one`(): Unit = runBlocking {
        server.enqueue(json(sessionJson("cps_demo_first")))
        val signedIn = ConsenzySessions.open(backend, "CUST-DEMO-0001")
        server.takeRequest() // POST /session

        val me = """{"principal_id":"p1","external_ref":"CUST-DEMO-0001","preferred_language":"en",
            "acts_through_guardian":false,"guardian_verified":false,"acting_as":"data_principal",
            "capabilities":["consents:write","requests:read","requests:write"]}"""
        server.enqueue(json(me))
        assertEquals("CUST-DEMO-0001", signedIn.consent.me().externalRef)
        val first = server.takeRequest()
        assertEquals("/v1/me", first.path)
        assertEquals("Bearer cps_demo_first", first.getHeader("Authorization"))

        server.enqueue(json("""{"detail":"invalid or expired session token"}""", code = 401))
        server.enqueue(json(sessionJson("cps_demo_second")))
        server.enqueue(json(me))
        signedIn.consent.me()
        assertEquals("Bearer cps_demo_first", server.takeRequest().getHeader("Authorization"))
        assertEquals("/session", server.takeRequest().path)
        assertEquals("Bearer cps_demo_second", server.takeRequest().getHeader("Authorization"))
    }
}
