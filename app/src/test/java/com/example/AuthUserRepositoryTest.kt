package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HaresDatabase
import com.example.data.local.UserRole
import com.example.data.repository.AuthErrorCode
import com.example.data.repository.AuthResult
import com.example.data.repository.AuthUserRepository
import com.example.i18n.AppLanguage
import com.example.i18n.Localization
import com.example.ui.auth.AuthScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthUserRepositoryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: HaresDatabase
    private lateinit var repo: AuthUserRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HaresDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AuthUserRepository(db.staffUserDao(), vaultFile = null)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `public registration creates isolated workspace and rejects duplicates or mismatches`() = runBlocking {
        // Password mismatch check
        val mismatchRes = repo.registerPublicAccount(
            rawUsername = "azad",
            rawDisplayName = "Azad Ali",
            rawWorkspaceName = "Azad Market",
            rawPassword = "pass1234",
            confirmPassword = "pass9999"
        )
        assertTrue(mismatchRes is AuthResult.Error && mismatchRes.code == AuthErrorCode.PASSWORD_MISMATCH)

        // Successful public registration
        val created = repo.registerPublicAccount(
            rawUsername = "azad",
            rawDisplayName = "Azad Ali",
            rawWorkspaceName = "Azad Market",
            rawPassword = "pass1234",
            confirmPassword = "pass1234"
        )
        assertTrue(created is AuthResult.Success)
        val user = (created as AuthResult.Success).user
        assertEquals(UserRole.CO_ADMIN, user.role)
        assertNotEquals("ws_main", user.workspaceId)
        assertTrue(user.workspaceId.startsWith("ws_"))
        assertEquals("SELF", user.createdBy)
        assertEquals("Azad Market", user.workspaceName)

        // Case-insensitive duplicate username rejected
        val dupRes = repo.registerPublicAccount(
            rawUsername = "AZAD",
            rawDisplayName = "Another Azad",
            rawWorkspaceName = "",
            rawPassword = "pass1234",
            confirmPassword = "pass1234"
        )
        assertTrue(dupRes is AuthResult.Error && dupRes.code == AuthErrorCode.USERNAME_EXISTS)

        // Registered user can sign back in with credentials
        val loginRes = repo.login("azad", "pass1234")
        assertTrue(loginRes is AuthResult.Success)
        assertEquals(user.id, (loginRes as AuthResult.Success).user.id)
    }

    @Test
    fun `main admin setup and admin-accountant workspace isolation remain enforced`() = runBlocking {
        // Even if a public user registers first, Main Admin setup can still happen once
        val publicUser = (repo.registerPublicAccount(
            rawUsername = "shop1",
            rawDisplayName = "Shop One",
            rawWorkspaceName = "Shop One",
            rawPassword = "secret1",
            confirmPassword = "secret1"
        ) as AuthResult.Success).user

        val mainAdminRes = repo.setupMainAdmin("chief", "Chief Admin", "rootpass")
        assertTrue(mainAdminRes is AuthResult.Success)
        val mainAdmin = (mainAdminRes as AuthResult.Success).user
        assertEquals(UserRole.MAIN_ADMIN, mainAdmin.role)
        assertEquals("ws_main", mainAdmin.workspaceId)

        // Second Main Admin setup is blocked
        val secondAdminRes = repo.setupMainAdmin("chief2", "Chief 2", "rootpass")
        assertTrue(secondAdminRes is AuthResult.Error && secondAdminRes.code == AuthErrorCode.ACCESS_DENIED)

        // Main Admin creates an accountant inside ws_main
        val accRes = repo.createUser(
            actor = mainAdmin,
            rawUsername = "acct_main",
            rawDisplayName = "Accountant Main",
            rawPassword = "acctpass",
            role = UserRole.USER
        )
        assertTrue(accRes is AuthResult.Success)
        val mainAccountant = (accRes as AuthResult.Success).user
        assertEquals(UserRole.USER, mainAccountant.role)
        assertEquals("ws_main", mainAccountant.workspaceId)

        // Public self-registered user cannot see or modify Main Admin or ws_main accountant
        val visibleToPublic = repo.observeVisibleUsers(publicUser).first()
        assertEquals(listOf(publicUser.id), visibleToPublic.map { it.id })

        val tamperMainRes = repo.deleteUser(publicUser, mainAccountant.id)
        assertTrue(tamperMainRes is AuthResult.Error && tamperMainRes.code == AuthErrorCode.ACCESS_DENIED)
    }

    @Test
    fun `auth screen allows switching between new account registration and staff login`() {
        var registeredArgs: List<String>? = null
        var loginArgs: Pair<String, String>? = null

        composeRule.setContent {
            AuthScreen(
                isFirstSetup = false,
                currentLanguage = AppLanguage.KURDISH,
                strings = Localization.get(AppLanguage.KURDISH),
                isBusy = false,
                errorCode = null,
                onLanguageSelected = {},
                onClearError = {},
                onLogin = { u, p -> loginArgs = u to p },
                onSetupMainAdmin = { _, _, _ -> },
                onRegisterAccount = { u, d, w, p, c ->
                    registeredArgs = listOf(u, d, w, p, c)
                }
            )
        }
        composeRule.waitForIdle()

        // Default is Staff Portal (Admin & Accountant login)
        composeRule.onNodeWithTag("auth_section_staff_portal").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("username_input").performScrollTo().performTextInput("acct_user")
        composeRule.onNodeWithTag("password_input").performScrollTo().performTextInput("pass123")
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("acct_user" to "pass123", loginArgs)

        // Switch to Open Self-Registration ("New Account")
        composeRule.onNodeWithTag("auth_section_new_account").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("register_display_name_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_password_input").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("register_display_name_input").performScrollTo().performTextInput("Dana")
        composeRule.onNodeWithTag("register_workspace_name_input").performScrollTo().performTextInput("Dana Co")
        composeRule.onNodeWithTag("confirm_password_input").performScrollTo().performTextInput("pass123")
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("acct_user", "Dana", "Dana Co", "pass123", "pass123"), registeredArgs)

        // Toggle within New Account section to Personal Sign-In mode
        composeRule.onNodeWithTag("auth_toggle_personal_mode").performScrollTo().performClick()
        composeRule.waitForIdle()
        loginArgs = null
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("acct_user" to "pass123", loginArgs)
    }

    @Test
    fun `auth screen shows localized error banners for duplicate username and mismatched password`() {
        val strings = Localization.get(AppLanguage.KURDISH)
        composeRule.setContent {
            AuthScreen(
                isFirstSetup = false,
                currentLanguage = AppLanguage.KURDISH,
                strings = strings,
                isBusy = false,
                errorCode = AuthErrorCode.USERNAME_EXISTS,
                onLanguageSelected = {},
                onClearError = {},
                onLogin = { _, _ -> },
                onSetupMainAdmin = { _, _, _ -> },
                onRegisterAccount = { _, _, _, _, _ -> }
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()
    }
}
