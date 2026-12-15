package com.example.familibalance.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.ui.theme.CloudIconType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Контроль целостности растрового набора иконок:
 *  - у каждого [FixIconType] реально существует drawable-ресурс;
 *  - моно-версии есть ровно у 9 тонируемых иконок;
 *  - [fixIconFor] покрывает весь «глиняный» набор, кроме CELEBRATION.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class FixIconMappingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** `getResourceEntryName` бросает NotFoundException, если ресурса нет. */
    private fun resourceName(type: FixIconType): String =
        context.resources.getResourceEntryName(type.res)

    @Test
    fun `every icon type resolves to a real drawable`() {
        FixIconType.entries.forEach { type ->
            val resName = context.resources.getResourceEntryName(type.res)
            assertTrue(
                "$type: ожидается имя вида ic_*, получено $resName",
                resName.startsWith("ic_")
            )
        }
    }

    @Test
    fun `all icon drawable names are unique`() {
        val names = FixIconType.entries.flatMap { type ->
            listOfNotNull(
                context.resources.getResourceEntryName(type.res),
                type.monoRes?.let { context.resources.getResourceEntryName(it) }
            )
        }
        assertEquals("имена drawable не должны повторяться", names.size, names.toSet().size)
    }

    @Test
    fun `mono versions exist for exactly nine tintable icons`() {
        val monoTypes = FixIconType.entries.filter { it.monoRes != null }.toSet()
        val expected = setOf(
            FixIconType.COIN,
            FixIconType.STAR,
            FixIconType.TROPHY,
            FixIconType.CAMERA,
            FixIconType.PENCIL,
            FixIconType.TRASH,
            FixIconType.CHECK,
            FixIconType.CROSS,
            FixIconType.LOCK
        )
        assertEquals(expected, monoTypes)
        // У моно-версии своё имя: ic_<name>_mono
        monoTypes.forEach { type ->
            val monoName = context.resources.getResourceEntryName(type.monoRes!!)
            assertTrue("$type: ожидается суффикс _mono, получено $monoName", monoName.endsWith("_mono"))
        }
    }

    @Test
    fun `fix icon covers every cloud icon type except celebration`() {
        CloudIconType.entries.forEach { cloudType ->
            val mapped = fixIconFor(cloudType)
            if (cloudType == CloudIconType.CELEBRATION) {
                assertNull("У CELEBRATION нет растровой иконки", mapped)
            } else {
                assertNotNull("$cloudType должен иметь растровую иконку", mapped)
            }
        }
    }

    @Test
    fun `expected total number of icon types`() {
        // 24 из fix_all_icons_complete + 11 из fix_missing_icons
        assertEquals(35, FixIconType.entries.size)
    }

    @Test
    fun `resource names match icon type names`() {
        assertEquals("ic_coin", resourceName(FixIconType.COIN))
        assertEquals("ic_check", resourceName(FixIconType.CHECK))
        assertEquals("ic_tab_home", resourceName(FixIconType.TAB_HOME))
        assertEquals(
            "ic_check_mono",
            context.resources.getResourceEntryName(FixIconType.CHECK.monoRes!!)
        )
    }
}
