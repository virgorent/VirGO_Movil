package mx.virgo.core.datastore

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/** `058`: la versión 2 agrega el refresh token; la 1 se sigue leyendo (sesiones de antes, RF-08). */
internal object SessionCodec {
    private const val VERSION_1 = 1
    private const val VERSION = 2

    fun encode(session: StoredSession): ByteArray =
        ByteArrayOutputStream().use { bytes ->
            DataOutputStream(bytes).use { output ->
                output.writeInt(VERSION)
                output.writeUTF(session.accessToken)
                output.writeUTF(session.account.accountId)
                output.writeUTF(session.account.name)
                output.writeUTF(session.account.email)
                output.writeUTF(session.account.role)
                output.writeLong(session.issuedAtMillis)
                output.writeLong(session.expiresAtMillis)
                output.writeUTF(session.refreshToken.orEmpty())
                output.writeLong(session.refreshExpiresAtMillis)
            }
            bytes.toByteArray()
        }

    fun decode(bytes: ByteArray): StoredSession =
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val version = input.readInt()
            if (version != VERSION && version != VERSION_1) throw IOException("Invalid session version")
            val base =
                StoredSession(
                    accessToken = input.readUTF(),
                    account = StoredAccount(input.readUTF(), input.readUTF(), input.readUTF(), input.readUTF()),
                    issuedAtMillis = input.readLong(),
                    expiresAtMillis = input.readLong(),
                )
            val session =
                if (version == VERSION_1) {
                    base
                } else {
                    base.copy(
                        refreshToken = input.readUTF().takeIf { it.isNotBlank() },
                        refreshExpiresAtMillis = input.readLong(),
                    )
                }
            if (input.available() != 0) throw IOException("Invalid session data")
            session
        }
}
