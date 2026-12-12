package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ModelUtils
import com.example.data.UserProfileDoc
import com.example.ui.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PulseChat", appName)
    }

    @Test
    fun `hindi localization resolves Hindi strings`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val hindiContext = LocaleHelper.createLocalizedContext(base, UserProfileDoc.LANG_HINDI)
        val chatsLabel = hindiContext.getString(R.string.tab_chats)
        val contactsLabel = hindiContext.getString(R.string.tab_contacts)
        assertEquals("चैट्स", chatsLabel)
        assertEquals("संपर्क", contactsLabel)
    }

    @Test
    fun `locale helper persists language selection`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocaleHelper.saveLanguage(context, UserProfileDoc.LANG_HINDI)
        assertEquals(UserProfileDoc.LANG_HINDI, LocaleHelper.getSavedLanguage(context))
        LocaleHelper.saveLanguage(context, UserProfileDoc.LANG_ENGLISH)
        assertEquals(UserProfileDoc.LANG_ENGLISH, LocaleHelper.getSavedLanguage(context))
    }

    @Test
    fun `model utils normalize handles and deterministic direct chat ids`() {
        val normalized = ModelUtils.normalizeHandleKey("  Alice.Dev@Gmail.com ")
        assertEquals("alice_dot_dev_at_gmail_dot_com", normalized)
        assertTrue(normalized.matches(Regex("^[a-zA-Z0-9_\\-]+$")))

        val idAB = ModelUtils.directConversationId("uid_alpha", "uid_beta")
        val idBA = ModelUtils.directConversationId("uid_beta", "uid_alpha")
        assertEquals(idAB, idBA)
        assertNotEquals(idAB, ModelUtils.directConversationId("uid_alpha", "uid_gamma"))

        assertEquals("AS", ModelUtils.buildInitials("Aarav Sharma"))
        assertEquals("PC", ModelUtils.buildInitials("   "))
    }
}
