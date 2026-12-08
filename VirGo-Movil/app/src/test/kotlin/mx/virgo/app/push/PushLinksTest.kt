package mx.virgo.app.push

import mx.virgo.app.workspace.DemoRole
import mx.virgo.app.workspace.pushRoute
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `055`: datos del push → enlace → pantalla del rol. */
class PushLinksTest {
    @After
    fun tearDown() {
        PushLinks.link.value?.let(PushLinks::consume)
    }

    @Test
    fun knownTypesBecomeNoticeLinks() {
        assertEquals("/quotes/q-1", PushLinks.linkFor("quote", "q-1"))
        assertEquals("/bookings/b-1", PushLinks.linkFor("booking", "b-1"))
        assertEquals("/conversations/c-1", PushLinks.linkFor("message", "c-1"))
    }

    @Test
    fun unknownTypeOpensNotices() {
        assertEquals(PushLinks.NOTICES_LINK, PushLinks.linkFor("payment", "p-1"))
    }

    @Test
    fun withoutTypeItIsNotAPush() {
        assertNull(PushLinks.linkFor(null, "q-1"))
        assertNull(PushLinks.linkFor("", "q-1"))
    }

    @Test
    fun unsafeIdIsDropped() {
        assertEquals("/quotes", PushLinks.linkFor("quote", "../../admin?x=1"))
        assertEquals("/quotes", PushLinks.linkFor("quote", null))
    }

    @Test
    fun linkIsConsumedOnlyOnce() {
        PushLinks.offer("quote", "q-1")
        assertEquals("/quotes/q-1", PushLinks.link.value)
        PushLinks.consume("/bookings/otro")
        assertEquals("/quotes/q-1", PushLinks.link.value)
        PushLinks.consume("/quotes/q-1")
        assertNull(PushLinks.link.value)
    }

    @Test
    fun eachRoleOpensItsOwnScreen() {
        assertEquals("quotes", pushRoute(DemoRole.CLIENT, "/quotes/q-1"))
        assertEquals("ownerRequests", pushRoute(DemoRole.OWNER, "/quotes/q-1"))
        assertEquals("providerRequests", pushRoute(DemoRole.PROVIDER, "/quotes/q-1"))
        assertEquals("messages", pushRoute(DemoRole.OWNER, "/conversations/c-1"))
        assertEquals("notifications", pushRoute(DemoRole.CLIENT, PushLinks.NOTICES_LINK))
    }
}
