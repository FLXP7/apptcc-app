package com.example.apptcc

import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.avatar.AchievementProgress
import com.example.apptcc.avatar.AvatarCategory
import com.example.apptcc.avatar.AvatarCustomizationScreen
import com.example.apptcc.avatar.AvatarMutationResult
import com.example.apptcc.avatar.AvatarRepository
import com.example.apptcc.avatar.AvatarUiState
import com.example.apptcc.avatar.AvatarViewModel
import com.example.apptcc.avatar.CindyAvatarPraiseCatalog
import com.example.apptcc.avatar.ClaimAchievementRequest
import com.example.apptcc.avatar.ClaimAchievementResult
import com.example.apptcc.avatar.ConsolidatedAvatarState
import com.example.apptcc.avatar.DefaultAvatarCatalog
import com.example.apptcc.avatar.EquipAvatarItemRequest
import com.example.apptcc.avatar.PurchaseAvatarItemRequest
import com.example.apptcc.ui.theme.AppTccTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AvatarCustomizationScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun avatarScreenSupportsFittingRoomClaimAchievementAndPurchaseCelebration() {
        val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val fakeRepo = object : AvatarRepository {
            override suspend fun fetchConsolidatedState(
                bearerToken: String,
                childId: String
            ): Result<ConsolidatedAvatarState> = error("Não esperado")

            override suspend fun purchaseItem(
                bearerToken: String,
                request: PurchaseAvatarItemRequest
            ): Result<AvatarMutationResult> = Result.success(AvatarMutationResult())

            override suspend fun equipItem(
                bearerToken: String,
                request: EquipAvatarItemRequest
            ): Result<AvatarMutationResult> = Result.success(AvatarMutationResult())

            override suspend fun claimAchievementReward(
                bearerToken: String,
                request: ClaimAchievementRequest
            ): Result<ClaimAchievementResult> = Result.success(
                ClaimAchievementResult(achievementId = request.achievementId)
            )
        }

        val readyAchievement = AchievementProgress(
            id = "ach_leitor_curioso",
            title = "Leitor Curioso",
            description = "Complete 5 jogos de Português.",
            rewardPoints = 100,
            currentProgress = 5,
            maxProgress = 5,
            isCompleted = true,
            isClaimed = false,
            iconName = "menu_book"
        )

        val viewModel = AvatarViewModel(
            repository = fakeRepo,
            scopeOverride = uiScope,
            initialState = AvatarUiState(
                achievementPointsBalance = 20,
                unlockedItemIds = DefaultAvatarCatalog.defaultUnlockedIds,
                equippedItemsByCategory = DefaultAvatarCatalog.defaultEquippedByCategory,
                selectedCategory = AvatarCategory.ROUPA,
                shopCatalog = DefaultAvatarCatalog.items,
                achievements = listOf(readyAchievement)
            )
        )
        viewModel.bindSession("child-ui-test", "tok-ui-test")
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val seededCachedFiles = listOf(
            "Uau, você desbloqueou uma nova conquista! Suas estrelas já estão brilhando na carteira!",
            "Ficou incrível! Esse acessório raro combinou super bem com o seu avatar!",
            "Inacreditável! Você conquistou um item lendário estudando e jogando! Estou muito orgulhosa de você!"
        ).map { phrase ->
            val sha256 = CindyAvatarPraiseCatalog.computeTtsAudioHash(phrase)
            File(targetContext.cacheDir, "cindy_${sha256}.mp3").also { file ->
                file.writeBytes(buildSilentWavBytes())
            }
        }

        try {
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    AppTccTheme {
                        AppSafeFrame {
                            val state by viewModel.uiState.collectAsState()
                            AvatarCustomizationScreen(
                                uiState = state,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleTryOnOrEquip = viewModel::toggleTryOnOrEquip,
                                onClearPreview = viewModel::clearPreview,
                                onBuyPreviewItem = viewModel::buyCurrentPreviewItem,
                                onClaimAchievementReward = viewModel::claimAchievementReward,
                                onConsumePurchaseAnimation = viewModel::consumePurchaseAnimationEvent,
                                onDismissCindyBanner = viewModel::dismissCindyBanner,
                                onDismissFeedback = viewModel::dismissFeedbackMessage
                            )
                        }
                    }
                }
            }

            compose.onNodeWithTag("achievements-red-badge").assertIsDisplayed()
            compose.onNodeWithText("Óculos").performClick()
            compose.onNodeWithTag("shop-item-oculos_inventor").performClick()

            compose.onNodeWithText("Modo Provador").assertIsDisplayed()
            compose.onNodeWithText("Faltam 50 pontos! Toque para ver Conquistas")
                .assertIsDisplayed()
                .performClick()

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Resgatar +100 Pontos!").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Resgatar +100 Pontos!").performClick()
            compose.onNodeWithText("Resgatado").assertIsDisplayed()

            androidx.test.espresso.Espresso.pressBack()
            compose.waitForIdle()

            compose.waitUntil(5_000) {
                compose.onAllNodesWithTag("achievements-red-badge").fetchSemanticsNodes().isEmpty() &&
                    compose.onAllNodesWithTag("cindy-stage-praise-banner").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Comprar por 70 pontos").fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNodeWithText("Comprar por 70 pontos").performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithTag("purchase-celebration-overlay").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Novo item conquistado!").assertIsDisplayed()
            compose.onNodeWithTag("purchase-celebration-overlay").performClick()
            compose.onNodeWithTag("cindy-stage-praise-banner").assertIsDisplayed()
            compose.onNodeWithText("Equipado").assertIsDisplayed()
        } finally {
            seededCachedFiles.forEach { it.delete() }
            compose.runOnUiThread { uiScope.cancel() }
        }
    }

    private fun buildSilentWavBytes(
        sampleRate: Int = 22050,
        durationMs: Int = 350
    ): ByteArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val dataSize = numSamples * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        return buffer.array()
    }
}
