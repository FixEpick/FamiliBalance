# Комплексный план улучшений FamiliBalance

План охватывает улучшение синхронизации, жетонов честности, купонов, клавиатур, экранов админ-панели и раздела сбросов.

---

## Proposed Changes

### 1. Жетоны и Щит честности (Honesty Shields)

#### [MODIFY] [ChildProfile.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/data/model/ChildProfile.kt)
- Добавить поле `val honestyShields: Int = 0` в `ChildProfileState` и `ChildProfileDto`.
- Обновить конвертеры `toDto()` и `fromDto()`.

#### [MODIFY] [MainViewModel.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/MainViewModel.kt) & [QuestReviewActions.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/viewmodel/actions/QuestReviewActions.kt)
- В `submitHonestAdmission`: не начислять `honestyTokens` при отправке заявки.
- В `adminApproveHonestAdmission`: при одобрении родителем начислять +1 `honestyTokens`. Если `honestyTokens >= 3`, списывать 3 жетона и прибавлять +1 `honestyShields`.

#### [MODIFY] [FinanceActions.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/viewmodel/actions/FinanceActions.kt)
- В `applyFineInternal`: если `honestyShields > 0`, списывать 1 щит, обнулять сумму штрафа (0 ₽), сохранять стрик и записывать в историю запись `"🛡 Сработал Щит честности — штраф отменён!"`.

#### [MODIFY] [HonestCatEntry.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/child/components/HonestCatEntry.kt) & [HonestCatSheet.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/child/HonestCatSheet.kt) & [strings.xml](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/res/values/strings.xml)
- Отображать прогресс жетонов (X / 3) и количество активных щитов (N).
- Показывать пояснение работы жетонов и щита честности.
- Добавить правила про щит в раздел «Правила».

---

### 2. Переработка блока «Купоны»

#### [MODIFY] [ParentGifts.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/data/model/ParentGifts.kt) & [ParentGiftCard.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/child/components/ParentGiftCard.kt)
- Переименовать блок в «Купоны» ("Обменяй монеты на приятные семейные привилегии").
- Заменить список на 6 новых купонов в сетке 2×3:
  1. `THANK_YOU`: Открытка: Спасибо за заботу — 30 ₽
  2. `MOVIE_NIGHT`: Купон: Выбор фильма или мультика на вечер — 50 ₽
  3. `CAR_MUSIC`: Купон: Выбор музыки в машине или дома — 50 ₽
  4. `FAMILY_DESSERT`: Купон: Любимый десерт или вкусняшка для семьи — 80 ₽
  5. `MEAL_CHOICE`: Купон: Выбор блюда на ужин или завтрак — 80 ₽
  6. `PARK_WALK`: Купон: Поход в парк или на прогулку по моему маршруту — 80 ₽

---

### 3. Клавиатуры, подъем экрана и редактирование квеста

#### [MODIFY] [CashOutDialog.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/child/components/CashOutDialog.kt)
- Включить `KeyboardOptions(keyboardType = KeyboardType.Number)` в поле ввода суммы.

#### [MODIFY] [QuestDeliveryScreen.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/child/QuestDeliveryScreen.kt) & [TasksScreen.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/child/TasksScreen.kt)
- Добавить `BringIntoViewRequester` + `onFocusEvent` для автоматической прокрутки поля комментария и кнопки выше клавиатуры.
- В `QuestDeliveryTarget` подставлять текущие `initialPhotoUrl` и `initialComment` при редактировании отправленного квеста.

---

### 4. Улучшения в админ-панели

#### [MODIFY] [AdminScreen.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/admin/AdminScreen.kt)
- Показывать кнопку «Войти как ребёнок» только на вкладке «Проверка» (Verification).

#### [MODIFY] [SettingsAdminScreen.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/admin/SettingsAdminScreen.kt)
- Удалить кнопку «🎁 Выдать разовый бонус-квест».
- Перенести кнопки отладочного профиля Fix и удаления аккаунта внутрь аккордеона «Безопасность».

#### [MODIFY] [QuickActionsCard.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/admin/verification/QuickActionsCard.kt)
- Заменить ленту чипов при штрафе на выпадающий список «Быстрые штрафы» с вертикальным перечислением вариантов.

#### [MODIFY] [AchievementsEditorSubScreen.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/admin/AchievementsEditorSubScreen.kt)
- Заменить захардкоженные чипы на раскрывающийся список активных заданий ребёнка (кроме `QuestFrequency.ONCE`).

---

### 5. Очистка и сбросы (10 пунктов)

#### [MODIFY] [ResetKind.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/admin/settings/ResetKind.kt), [ResetsSection.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/feature/admin/settings/ResetsSection.kt) & [AchievementActions.kt](file:///C:/Users/vadim/Desktop/Proect/FamiliBalance/app/src/main/java/com/example/familibalance/viewmodel/actions/AchievementActions.kt)
1. `QUESTS` — Активные задания
2. `ACHIEVEMENTS` — Достижения и уровень (`isClaimed = false`, `level = 1`, `xp = 0L`, счетчики 0)
3. `HONEST` — Честное признание (`honestAdmissionStatus = AVAILABLE`, `text = ""`, `lastDate = ""`, `honestyTokens = 0`, `honestyShields = 0`)
4. `HISTORY` — История операций (`historyItems = emptyList()`, `balanceBase = null`)
5. `BALANCE` — Текущий баланс (`balance = 0`, `cashoutRequests = emptyList()`)
6. `STREAK` — Серия дней без штрафов (`streakDays = 0`, `perfectDaysStreak = 0`, `lastPerfectDayDate = null`)
7. `SCREEN_TIME` — Купленное экранное время (`boughtMinutesToday = 0`)
8. `DREAM` — Цель-мечта
9. `THEME` — Оформление и стиль (сброс темы, рамки `NONE`, тем и аватаров до начальных)
10. `ALL` — Сбросить до заводских настроек (полное обнуление)

---

## Verification Plan

### Automated Tests
- Запуск `./gradlew compileDebugKotlin`
- Обновление и запуск `./gradlew testDebugUnitTest` (тесты на начисление щитов, списание щита при штрафе, сбросы)

### Manual Verification
- Сборка и установка на эмулятор (`emulator-5554`)
