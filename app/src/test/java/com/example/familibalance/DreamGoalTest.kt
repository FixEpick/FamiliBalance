package com.example.familibalance

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.HistoryType
import com.example.familibalance.data.repository.FamilyRepository
import com.example.familibalance.viewmodel.actions.DreamMoneyResult
import com.example.familibalance.viewmodel.actions.addToDreamGoal
import com.example.familibalance.viewmodel.actions.claimDreamGoal
import com.example.familibalance.viewmodel.actions.dreamDepositAmount
import com.example.familibalance.viewmodel.actions.migrateDreamSavingsIfNeeded
import com.example.familibalance.viewmodel.actions.resetDream
import com.example.familibalance.viewmodel.actions.setDreamGoal
import com.example.familibalance.viewmodel.actions.withdrawFromDreamGoal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Тесты копилки цели-мечты: свободный баланс и накопления раздельно,
 * а инвариант леджера `balance = balanceBase + Σ amountValue` не ломается
 * ни одной операцией (AGENTS.md §4).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DreamGoalTest {

    /**
     * Fake-репозиторий повторяет ключевую часть продакшн-реализации:
     * при записи профиля баланс пересчитывается как balanceBase + Σ истории.
     * Без этого проверка инварианта была бы тривиальной.
     */
    private class FakeFamilyRepository : FamilyRepository {
        val children = mutableMapOf<String, ChildProfileState>()

        override val isSynced: StateFlow<Boolean> = MutableStateFlow(true)
        override val isSyncing: StateFlow<Boolean> = MutableStateFlow(false)
        override val onRemoteStateChanged: SharedFlow<Unit> = MutableSharedFlow()
        override var selectedChildId: String = "user_1"

        override fun childrenSnapshot(): Map<String, ChildProfileState> = children.toMap()
        override fun getChild(userId: String): ChildProfileState? = children[userId]
        override fun getAllChildren(): List<ChildProfileState> = children.values.toList()
        override fun selectChild(childId: String, pushRemote: Boolean) {
            selectedChildId = childId
        }
        override fun loadState() {}
        override fun saveLocal() {}
        override fun saveAndSync(onlyChildId: String?) {}
        override fun checkResets() {}
        override fun pushChildProfile(child: ChildProfileState) {}
        override fun syncNow(childId: String?) {}
        override fun updateChildProfile(profile: ChildProfileState) {
            val moneySum = profile.historyItems.sumOf { it.amountValue ?: 0 }
            val base = profile.balanceBase ?: (profile.balance - moneySum)
            children[profile.id] = profile.copy(balanceBase = base, balance = base + moneySum)
        }
    }

    private lateinit var repository: FakeFamilyRepository
    private lateinit var viewModel: MainViewModel

    private fun child(
        balance: Int = 100,
        target: Int = 60,
        saved: Int = 0,
        title: String = "Велосипед"
    ) = ChildProfileState(
        id = "user_1",
        name = "Тест",
        avatar = "🧒",
        initialBalance = balance
    ).copy(
        lastDailyResetDate = LocalDate.now().toString(),
        dreamTitle = title,
        dreamTarget = target,
        dreamSaved = saved
    )

    /** Инвариант леджера: баланс равен базе плюс сумма денежных записей истории. */
    private fun assertLedger(profile: ChildProfileState) {
        val moneySum = profile.historyItems.sumOf { it.amountValue ?: 0 }
        assertEquals(
            "balance должен равняться balanceBase + Σ amountValue",
            profile.balance,
            (profile.balanceBase ?: 0) + moneySum
        )
    }

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        repository = FakeFamilyRepository()
        viewModel = MainViewModel(app, repository)
        runBlocking {
            withTimeoutOrNull(5_000) { viewModel.isInitializing.first { !it } }
        }
        viewModel.bonusChestRoller = { _ -> null }
    }

    @Test
    fun `dreamDepositAmount caps by balance and remaining`() {
        assertEquals(10, dreamDepositAmount(balance = 100, saved = 0, target = 60, wanted = 10))
        assertEquals(100, dreamDepositAmount(balance = 100, saved = 0, target = 500, wanted = 300))
        assertEquals(20, dreamDepositAmount(balance = 100, saved = 40, target = 60, wanted = 50))
        assertEquals(0, dreamDepositAmount(balance = 0, saved = 0, target = 60, wanted = 10))
        assertEquals(0, dreamDepositAmount(balance = 100, saved = 60, target = 60, wanted = 10))
        assertEquals(0, dreamDepositAmount(balance = 100, saved = 0, target = 60, wanted = -5))
    }

    @Test
    fun `deposit moves money from balance to jar and keeps ledger`() {
        repository.children["user_1"] = child()

        val result = viewModel.addToDreamGoal("user_1", 25)

        assertEquals(DreamMoneyResult.SUCCESS, result)
        val updated = repository.children["user_1"]!!
        assertEquals(75, updated.balance)
        assertEquals(25, updated.dreamSaved)
        val entry = updated.historyItems.first()
        assertEquals(HistoryType.DREAM_DEPOSIT, entry.type)
        assertEquals(-25, entry.amountValue)
        assertLedger(updated)
    }

    @Test
    fun `deposit more than free balance is rejected without side effects`() {
        repository.children["user_1"] = child(balance = 30)

        val result = viewModel.addToDreamGoal("user_1", 50)

        assertEquals(DreamMoneyResult.NOT_ENOUGH_BALANCE, result)
        val unchanged = repository.children["user_1"]!!
        assertEquals(30, unchanged.balance)
        assertEquals(0, unchanged.dreamSaved)
        assertTrue(unchanged.historyItems.isEmpty())
    }

    @Test
    fun `deposit caps at remaining goal amount`() {
        repository.children["user_1"] = child(balance = 100, target = 60, saved = 40)

        val result = viewModel.addToDreamGoal("user_1", 50)

        assertEquals(DreamMoneyResult.SUCCESS, result)
        val updated = repository.children["user_1"]!!
        assertEquals(80, updated.balance)
        assertEquals(60, updated.dreamSaved)
        assertEquals(-20, updated.historyItems.first().amountValue)
        assertLedger(updated)
    }

    @Test
    fun `deposit into a fully saved goal is rejected`() {
        repository.children["user_1"] = child(balance = 100, target = 60, saved = 60)

        val result = viewModel.addToDreamGoal("user_1", 10)

        assertEquals(DreamMoneyResult.GOAL_FULL, result)
        assertEquals(100, repository.children["user_1"]!!.balance)
    }

    @Test
    fun `deposit requires a goal`() {
        repository.children["user_1"] = child(target = 0)

        assertEquals(DreamMoneyResult.NO_GOAL, viewModel.addToDreamGoal("user_1", 10))
    }

    @Test
    fun `withdraw returns money to free balance`() {
        repository.children["user_1"] = child(balance = 75, target = 60, saved = 25)

        val result = viewModel.withdrawFromDreamGoal("user_1", 25)

        assertEquals(DreamMoneyResult.SUCCESS, result)
        val updated = repository.children["user_1"]!!
        assertEquals(100, updated.balance)
        assertEquals(0, updated.dreamSaved)
        val entry = updated.historyItems.first()
        assertEquals(HistoryType.DREAM_WITHDRAW, entry.type)
        assertEquals(25, entry.amountValue)
        assertLedger(updated)
    }

    @Test
    fun `withdraw more than saved is rejected`() {
        repository.children["user_1"] = child(balance = 75, saved = 25)

        assertEquals(DreamMoneyResult.NOT_ENOUGH_SAVED, viewModel.withdrawFromDreamGoal("user_1", 30))
        assertEquals(25, repository.children["user_1"]!!.dreamSaved)
    }

    @Test
    fun `claim does not change free balance and clears the goal`() {
        repository.children["user_1"] = child(balance = 40, target = 60, saved = 60)

        viewModel.claimDreamGoal("user_1")

        val updated = repository.children["user_1"]!!
        // Деньги уже выведены из свободного баланса при пополнении копилки:
        // закрытие цели баланс не трогает.
        assertEquals(40, updated.balance)
        assertEquals(0, updated.dreamSaved)
        assertEquals(0, updated.dreamTarget)
        assertEquals("", updated.dreamTitle)
        val entry = updated.historyItems.first()
        assertEquals(HistoryType.DREAM_CLAIMED, entry.type)
        assertEquals(null, entry.amountValue)
        assertLedger(updated)
    }

    @Test
    fun `claim is refused while the jar is not full`() {
        repository.children["user_1"] = child(balance = 40, target = 60, saved = 59)

        viewModel.claimDreamGoal("user_1")

        val unchanged = repository.children["user_1"]!!
        assertEquals(59, unchanged.dreamSaved)
        assertEquals(60, unchanged.dreamTarget)
        assertTrue(unchanged.historyItems.isEmpty())
    }

    @Test
    fun `claim returns surplus above target to free balance`() {
        repository.children["user_1"] = child(balance = 0, target = 60, saved = 70)

        viewModel.claimDreamGoal("user_1")

        val updated = repository.children["user_1"]!!
        assertEquals(10, updated.balance)
        assertEquals(0, updated.dreamSaved)
        assertLedger(updated)
    }

    @Test
    fun `lowering the goal returns the excess to free balance`() {
        repository.children["user_1"] = child(balance = 40, target = 100, saved = 60)

        viewModel.setDreamGoal("user_1", "Велосипед", 50)

        val updated = repository.children["user_1"]!!
        assertEquals(50, updated.dreamSaved)
        assertEquals(50, updated.balance)
        assertEquals(HistoryType.DREAM_WITHDRAW, updated.historyItems.first().type)
        assertEquals(10, updated.historyItems.first().amountValue)
        assertLedger(updated)
    }

    @Test
    fun `reset dream returns savings to free balance`() {
        repository.children["user_1"] = child(balance = 40, target = 60, saved = 60)

        viewModel.resetDream("user_1")

        val updated = repository.children["user_1"]!!
        assertEquals(100, updated.balance)
        assertEquals(0, updated.dreamSaved)
        assertEquals(0, updated.dreamTarget)
        assertLedger(updated)
    }

    @Test
    fun `migration moves old progress into the jar once`() {
        // Legacy-профиль: цель есть, копилки ещё нет, в истории нет переводов.
        repository.children["user_1"] = child(balance = 100, target = 60, saved = 0)

        viewModel.migrateDreamSavingsIfNeeded("user_1")
        val migrated = repository.children["user_1"]!!
        assertEquals(60, migrated.dreamSaved)
        assertEquals(40, migrated.balance)
        assertLedger(migrated)

        // Повторный вызов ничего не делает (идемпотентность).
        viewModel.migrateDreamSavingsIfNeeded("user_1")
        val again = repository.children["user_1"]!!
        assertEquals(60, again.dreamSaved)
        assertEquals(40, again.balance)
        assertEquals(1, again.historyItems.count { it.type == HistoryType.DREAM_DEPOSIT })
    }

    @Test
    fun `migration skips profiles without a goal`() {
        repository.children["user_1"] = child(balance = 100, target = 0, saved = 0)

        viewModel.migrateDreamSavingsIfNeeded("user_1")

        val unchanged = repository.children["user_1"]!!
        assertEquals(100, unchanged.balance)
        assertEquals(0, unchanged.dreamSaved)
        assertTrue(unchanged.historyItems.isEmpty())
    }
}
