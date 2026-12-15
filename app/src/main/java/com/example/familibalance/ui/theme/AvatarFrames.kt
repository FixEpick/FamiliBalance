package com.example.familibalance.ui.theme

import androidx.annotation.StringRes
import com.example.familibalance.R

/**
 * Рамки карточки баланса в «Магазине стиля» (вкладка «Рамки»).
 *
 * С версии 2.5.15 рамка обводит **карточку баланса** на главной
 * (горизонтальные картинки `frame_card_*`), а не аватар.
 *
 * В профиль сохраняется [AvatarFrameType.name] ("NONE", "FIRE", ...).
 * Старые ID (NEON, GUARDIAN, ROYAL_GOLD, STAR_LEGEND) продолжают
 * работать через алиасы — см. [avatarFrameTypeOf] и [migrateFrameId].
 *
 * NONE — бесплатная и открыта по умолчанию; NEON_TECH/FIRE покупаются
 * за монеты; NATURE_WOOD/ICE_CRYSTAL/SPACE_GALAXY открываются по уровню;
 * GREEN_VINES/ROYAL_CROWN/PURPLE_WINGED — за последнее достижение ветки
 * «Дневник» / «Шкаф» / «Комната».
 */
enum class AvatarFrameType(
    @StringRes val titleRes: Int,
    val unlockRule: ThemeUnlockRule = ThemeUnlockRule.Free
) {
    NONE(R.string.frame_none),
    NEON_TECH(R.string.frame_neon_tech, ThemeUnlockRule.Paid(price = 150)),
    FIRE(R.string.frame_fire, ThemeUnlockRule.Paid(price = 150)),
    NATURE_WOOD(R.string.frame_nature_wood, ThemeUnlockRule.Level(minLevel = 5)),
    ICE_CRYSTAL(R.string.frame_ice_crystal, ThemeUnlockRule.Level(minLevel = 10)),
    SPACE_GALAXY(R.string.frame_space_galaxy, ThemeUnlockRule.Level(minLevel = 15)),
    GREEN_VINES(
        R.string.frame_green_vines,
        ThemeUnlockRule.Achievement(
            achievementTitle = "Легенда Сервера",
            titleRes = R.string.sys_ach_diary_50_title
        )
    ),
    ROYAL_CROWN(
        R.string.frame_royal_crown,
        ThemeUnlockRule.Achievement(
            achievementTitle = "Бог Гардероба",
            titleRes = R.string.sys_ach_wardrobe_50_title
        )
    ),
    PURPLE_WINGED(
        R.string.frame_purple_winged,
        ThemeUnlockRule.Achievement(
            achievementTitle = "Властелин Квадратных Метров",
            titleRes = R.string.sys_ach_room_50_title
        )
    )
}

/**
 * Старые ID рамок (до 2.5.15) → новые типы.
 *
 * Нужны, чтобы профили в локальном кэше и в облаке не потеряли уже
 * купленную/выбранную рамку после замены набора.
 */
private val LEGACY_FRAME_ALIASES: Map<String, AvatarFrameType> = mapOf(
    "NEON" to AvatarFrameType.NEON_TECH,
    "FIRE" to AvatarFrameType.FIRE,
    "GUARDIAN" to AvatarFrameType.NATURE_WOOD,
    "ROYAL_GOLD" to AvatarFrameType.ROYAL_CROWN,
    "STAR_LEGEND" to AvatarFrameType.PURPLE_WINGED
)

/** ID рамок, доступных бесплатно по умолчанию. */
val DefaultUnlockedFrameIds: List<String> =
    AvatarFrameType.entries.filter { it.unlockRule is ThemeUnlockRule.Free }.map { it.name }

/**
 * Доступна ли рамка профилю: бесплатная, уже купленная
 * (name или его старый алиас есть в unlockedFrames), достигнут нужный
 * уровень или заявлено привязанное достижение.
 */
fun AvatarFrameType.isFrameUnlocked(
    unlockedFrames: List<String>,
    level: Int,
    claimedAchievementTitles: Set<String> = emptySet()
): Boolean {
    if (unlockRule is ThemeUnlockRule.Free) return true
    if (isFrameOwned(unlockedFrames)) return true
    return when (val rule = unlockRule) {
        is ThemeUnlockRule.Level -> level >= rule.minLevel
        is ThemeUnlockRule.Achievement -> rule.achievementTitle in claimedAchievementTitles
        else -> false
    }
}

/** Имя рамки или любой её старый ID есть в списке купленных. */
private fun AvatarFrameType.isFrameOwned(unlockedFrames: List<String>): Boolean {
    if (unlockedFrames.any { it.equals(name, ignoreCase = true) }) return true
    return LEGACY_FRAME_ALIASES.any { (legacy, type) ->
        type == this && unlockedFrames.any { it.equals(legacy, ignoreCase = true) }
    }
}

/** ID рамок, открывающихся заявленными (isClaimed) достижениями. */
fun achievementFrameIds(claimedAchievementTitles: Set<String>): Set<String> =
    AvatarFrameType.entries.mapNotNull { type ->
        val rule = type.unlockRule as? ThemeUnlockRule.Achievement ?: return@mapNotNull null
        if (rule.achievementTitle in claimedAchievementTitles) type.name else null
    }.toSet()

/** Маппинг сохранённого frameId на тип рамки; неизвестное → NONE. */
fun avatarFrameTypeOf(frameId: String?): AvatarFrameType {
    val id = frameId?.trim().orEmpty()
    if (id.isEmpty()) return AvatarFrameType.NONE
    AvatarFrameType.entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
        ?.let { return it }
    LEGACY_FRAME_ALIASES.entries
        .firstOrNull { it.key.equals(id, ignoreCase = true) }
        ?.let { return it.value }
    return AvatarFrameType.NONE
}

/** Старое имя сохранённой рамки → актуальное (для миграции профилей). */
fun migrateFrameId(frameId: String?): String {
    val id = frameId?.trim().orEmpty()
    if (id.isEmpty()) return AvatarFrameType.NONE.name
    AvatarFrameType.entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
        ?.let { return it.name }
    LEGACY_FRAME_ALIASES.entries
        .firstOrNull { it.key.equals(id, ignoreCase = true) }
        ?.let { return it.value.name }
    return AvatarFrameType.NONE.name
}

/**
 * Миграция списка купленных рамок: старые ID заменяются актуальными,
 * дубли убираются, NONE всегда остаётся доступной.
 *
 * Если передана выбранная рамка [selectedFrameId] и после миграции она
 * не входит в список (например, старый GUARDIAN стал уровневой
 * NATURE_WOOD), она добавляется в доступные — иначе выбранная рамка
 * «потерялась» бы у пользователя.
 */
fun migrateFrameIds(
    unlockedFrames: List<String>,
    selectedFrameId: String? = null
): List<String> {
    val migrated = unlockedFrames
        .map { migrateFrameId(it) }
        .filter { it != AvatarFrameType.NONE.name }
        .distinct()
    val selected = migrateFrameId(selectedFrameId)
    val withSelected = if (selected == AvatarFrameType.NONE.name || selected in migrated) {
        migrated
    } else {
        migrated + selected
    }
    return (DefaultUnlockedFrameIds + withSelected).distinct()
}
