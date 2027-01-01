package winterliy.nationing

import java.util.UUID

enum class Power { APPOINT, DISMISS, PROPOSE_AMENDMENT, RATIFY, APPROVE_BUDGET, CITIZENSHIP, TERRITORY, TAX }

data class Office(val institution: String, val title: String)

data class Constitution(val revision: Long, val grants: Map<Office, Set<Power>>) {
    fun allows(office: Office, power: Power) = power in grants[office].orEmpty()
}

data class ExternalIdentity(val player: UUID, val inazinaUserId: String)

interface InazinaIdentities {
    suspend fun find(player: UUID): ExternalIdentity?
}
