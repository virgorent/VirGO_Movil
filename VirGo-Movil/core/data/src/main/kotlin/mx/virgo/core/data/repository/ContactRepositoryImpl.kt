package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ContactMessage
import mx.virgo.core.domain.ContactRepository
import mx.virgo.core.network.api.ContactApi
import mx.virgo.core.network.api.ContactRequestDto
import javax.inject.Inject

class ContactRepositoryImpl
    @Inject
    constructor(
        private val contactApi: ContactApi,
    ) : ContactRepository {
        override suspend fun send(message: ContactMessage): AppResult<Unit> =
            contractCall {
                contactApi
                    .send(ContactRequestDto(message.name.trim(), message.email.trim(), message.message.trim()))
                    .unit()
            }
    }
