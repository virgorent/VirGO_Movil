package mx.virgo.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.time.LocalDate
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Spec 040: la configuración de seguridad de red fija las llaves de las raíces de Amazon para la API.
 * Corre en la JVM sobre los XML del proyecto, así que también protege los builds que no se prueban en un
 * dispositivo.
 */
class CertificatePinningConfigTest {
    private val main = load("src/main/res/xml/network_security_config.xml")
    private val debug = load("src/debug/res/xml/network_security_config.xml")

    @Test
    fun onlyHttpsByDefault() {
        listOf(main, debug).forEach { config ->
            val base = config.children("base-config").single()
            assertEquals("false", base.getAttribute("cleartextTrafficPermitted"))
        }
    }

    @Test
    fun apiDomainAndItsSubdomainsArePinned() {
        val domain = apiDomainConfig(main).children("domain").single()
        assertEquals(API_DOMAIN, domain.textContent.trim())
        assertEquals("true", domain.getAttribute("includeSubdomains"))
        assertEquals("false", apiDomainConfig(main).getAttribute("cleartextTrafficPermitted"))
    }

    @Test
    fun pinsAreSha256KeysWithTodaysRootAndBackups() {
        val pins = pins(main)
        assertTrue("Se necesita al menos un pin de respaldo", pins.size >= 2)
        assertTrue("Falta Amazon Root CA 1, la raíz que usa hoy API Gateway", AMAZON_ROOT_CA_1 in pins)
        pins.forEach { pin -> assertTrue("Pin mal formado: $pin", BASE64_SHA256.matches(pin)) }
        assertEquals(pins.size, pins.toSet().size)
    }

    @Test
    fun pinsExpireLaterThanTheRenewalWindow() {
        val expiration = LocalDate.parse(apiDomainConfig(main).children("pin-set").single().getAttribute("expiration"))
        assertTrue(
            "Los pins vencen el $expiration: renuévalos (specs/040-certificate-pinning/plan.md)",
            expiration.isAfter(LocalDate.now().plusDays(RENEWAL_WINDOW_DAYS)),
        )
    }

    @Test
    fun debugBuildPinsTheSameKeysAndOnlyAllowsTheEmulatorOverHttp() {
        assertEquals(pins(main), pins(debug))
        val cleartext =
            debug
                .children("domain-config")
                .filter { it.getAttribute("cleartextTrafficPermitted") == "true" }
                .flatMap { it.children("domain") }
                .map { it.textContent.trim() }
        assertEquals(listOf(EMULATOR_HOST), cleartext)
        assertFalse(main.children("domain-config").any { it.getAttribute("cleartextTrafficPermitted") == "true" })
    }

    private fun apiDomainConfig(config: Element): Element =
        config.children("domain-config").single { element ->
            element.children("domain").any { it.textContent.trim() == API_DOMAIN }
        }

    private fun pins(config: Element): List<String> =
        apiDomainConfig(config)
            .children("pin-set")
            .single()
            .children("pin")
            .onEach { assertEquals("SHA-256", it.getAttribute("digest")) }
            .map { it.textContent.trim() }

    private fun Element.children(tag: String): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

    private fun load(path: String): Element =
        DocumentBuilderFactory
            .newInstance()
            .apply {
                isExpandEntityReferences = false
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }.newDocumentBuilder()
            .parse(File(path))
            .documentElement

    private companion object {
        const val API_DOMAIN = "execute-api.us-east-1.amazonaws.com"
        const val EMULATOR_HOST = "10.0.2.2"
        const val AMAZON_ROOT_CA_1 = "++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI="
        const val RENEWAL_WINDOW_DAYS = 60L
        val BASE64_SHA256 = Regex("^[A-Za-z0-9+/]{43}=$")
    }
}
