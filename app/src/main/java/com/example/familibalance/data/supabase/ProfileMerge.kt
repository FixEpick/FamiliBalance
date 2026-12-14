package com.example.familibalance.data.supabase

import com.example.familibalance.data.model.BonusQuest
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.CustomQuest
import com.example.familibalance.data.model.QuestStatus

/**
 * Вспомогательная логика слияния профилей при конфликте версий
 * и проверки инвариантов леджера (баланс / история).
 */
object ProfileMerge {

    /**
     * Слияние при конфликте версий save_profile_state:
     * Серверная версия побеждает по статусам квестов, подлежащих одобрению родителем
     * (READY_TO_CLAIM, APPROVED, CLAIMED или имеющим rejectReason),
     * а новые локальные действия ребёнка (PENDING) или новые квесты объединяются.
     */
    fun mergeConflictState(
        serverChild: ChildProfileState,
        freshLocal: ChildProfileState,
        serverVersion: Long
    ): ChildProfileState {
        fun resolveBonusQuestStatus(serverBq: BonusQuest, localBq: BonusQuest?): BonusQuest {
            if (localBq == null) return serverBq
            val isServerConfirmed = serverBq.status == QuestStatus.READY_TO_CLAIM ||
                    serverBq.status == QuestStatus.APPROVED ||
                    serverBq.status == QuestStatus.CLAIMED ||
                    !serverBq.rejectReason.isNullOrBlank()
            if (isServerConfirmed) return serverBq
            if (localBq.status == QuestStatus.PENDING) return localBq
            return serverBq
        }

        fun resolveCustomQuestStatus(serverCq: CustomQuest, localCq: CustomQuest?): CustomQuest {
            if (localCq == null) return serverCq
            val isServerConfirmed = serverCq.status == QuestStatus.READY_TO_CLAIM ||
                    serverCq.status == QuestStatus.APPROVED ||
                    serverCq.status == QuestStatus.CLAIMED ||
                    !serverCq.rejectReason.isNullOrBlank()
            if (isServerConfirmed) return serverCq
            if (localCq.status == QuestStatus.PENDING) return localCq
            return serverCq
        }

        return serverChild.copy(
            balance = maxOf(serverChild.balance, freshLocal.balance),
            boughtMinutesToday = maxOf(serverChild.boughtMinutesToday, freshLocal.boughtMinutesToday),
            // Копилка цели-мечты: берём большее значение, но не выше цели —
            // «зависшие» сверх цели монеты не должны теряться из виду.
            dreamSaved = maxOf(serverChild.dreamSaved, freshLocal.dreamSaved)
                .coerceAtMost(maxOf(serverChild.dreamTarget, freshLocal.dreamTarget)),
            pendingQuests = (serverChild.pendingQuests + freshLocal.pendingQuests).distinctBy { it.title to it.description },
            bonusQuests = serverChild.bonusQuests.map { serverBq ->
                val localBq = freshLocal.bonusQuests.firstOrNull { it.id == serverBq.id }
                resolveBonusQuestStatus(serverBq, localBq)
            } + freshLocal.bonusQuests.filter { serverChild.bonusQuests.none { b -> b.id == it.id } },
            customQuests = serverChild.customQuests.map { serverCq ->
                val localCq = freshLocal.customQuests.firstOrNull { it.id == serverCq.id }
                resolveCustomQuestStatus(serverCq, localCq)
            } + freshLocal.customQuests.filter { serverChild.customQuests.none { c -> c.id == it.id } },
            historyItems = (serverChild.historyItems + freshLocal.historyItems).distinctBy { it.date to it.time },
            // Версия якорится к СЕРВЕРНОЙ, а не к локальной: локальный счётчик
            // мог уйти вперёд, пока push'и падали (revision 15 против 4 на сервере).
            // При maxOf(local, server)+1 retry снова не совпадал с ожидаемой
            // версией и конфликт зацикливался — изменения никогда не сохранялись.
            stateVersion = serverVersion + 1,
            stateUpdatedAt = System.currentTimeMillis()
        )
    }

    /**
     * Проверка инварианта леджера: отрицательный баланс недопустим.
     */
    fun verifyLedgerInvariant(child: ChildProfileState): Boolean {
        return child.balance >= 0
    }
}
