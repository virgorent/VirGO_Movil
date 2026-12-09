package mx.virgo.app.session

import mx.virgo.app.push.PushDeviceRegistry

/** Registro de push falso: cuenta las llamadas y el orden respecto del logout remoto. */
class FakePushDeviceRegistry : PushDeviceRegistry {
    val events = mutableListOf<String>()

    override suspend fun sync(token: String?) {
        events += "sync"
    }

    override suspend fun unregister() {
        events += "unregister"
    }

    override suspend fun forget() {
        events += "forget"
    }
}
