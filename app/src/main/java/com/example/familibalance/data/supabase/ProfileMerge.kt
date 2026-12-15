package com.example.familibalance.data.supabase

import com.example.familibalance.data.model.BonusQuest
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.CustomQuest
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.QuestStatus

/**
 * Вспомогательная логика слияния профилей при конфликте версий
 * и проверки инвариантов леджера (баланс / история).
 */
object ProfileMerge {

    /**
     * Объединение историй как МУЛЬТИМНОЖЕСТВ: каждая запись учитывается
     * столько раз, сколько её реально было на «богатой» стороне.
     *
     * Раньше здесь стоял `distinctBy { it.date to it.time }`, и это ломало
     * леджер баланса: все записи одной операции (например, оценки дневника —
     * «Оценка 5», «Оценка 5», «Оценка 4», «Штраф: Оценка 2») пишутся с одним
     * и тем же временем и схлопывались в одну, из-за чего сумма истории
     * переставала совпадать с балансом, а следующий пересчёт
     * `balance = balanceBase + Σ amountValue` уводил баланс в минус.
     *
     * Порядок сохраняется: сначала серверные записи, затем локальные,
     * которых на сервере ещё нет.
     */
    internal fun unionHistory(
        server: List<HistoryData>,
        local: List<HistoryData>
    ): List<HistoryData> {
        val result = server.toMutableList()
        // Сколько раз каждая запись уже учтена с серверной стороны.
        val seen = server.groupingBy { it }.eachCount().toMutableMap()
        for (item in local) {
            val left = seen[item] ?: 0
            if (left > 0) {
                seen[item] = left - 1
            } else {
                result += item
            }
        }
        return result
    }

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

        // История — мультимножественное объединение без схлопывания.
        val mergedHistory = unionHistory(serverChild.historyItems, freshLocal.historyItems)
        // Баланс — не меньше max(сервер, локально) и НИКОГДА отрицательный.
        val mergedBalance = maxOf(serverChild.balance, freshLocal.balance).coerceAtLeast(0)
        // balanceBase пересчитываем так, чтобы инвариант
        // balance = balanceBase + Σ amountValue выполнялся ТОЧНО.
        // Иначе следующий updateChildProfile пересчитал бы баланс по
        // «чужой» базе и увёл его в минус.
        val mergedBase = mergedBalance - mergedHistory.sumOf { it.amountValue ?: 0 }

        return serverChild.copy(
            balance = mergedBalance,
            balanceBase = mergedBase,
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
            historyItems = mergedHistory,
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
