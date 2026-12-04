package com.example.apptcc

import com.example.apptcc.ai.AiFeedbackNetworkModule
import com.example.apptcc.avatar.AchievementProgress
import com.example.apptcc.avatar.AvatarApiService
import com.example.apptcc.avatar.AvatarCategory
import com.example.apptcc.avatar.AvatarDesignTokens
import com.example.apptcc.avatar.AvatarMutationResult
import com.example.apptcc.avatar.AvatarRepository
import com.example.apptcc.avatar.AvatarSeedLoader
import com.example.apptcc.avatar.AvatarShopItem
import com.example.apptcc.avatar.AvatarUiState
import com.example.apptcc.avatar.AvatarViewModel
import com.example.apptcc.avatar.CindyAvatarPraiseCatalog
import com.example.apptcc.avatar.CindyAvatarTriggerType
import com.example.apptcc.avatar.ClaimAchievementRequest
import com.example.apptcc.avatar.ClaimAchievementResult
import com.example.apptcc.avatar.CompleteMatchApiRequest
import com.example.apptcc.avatar.CompleteMatchDataDto
import com.example.apptcc.avatar.ConsolidatedAvatarState
import com.example.apptcc.avatar.DefaultAvatarRepository
import com.example.apptcc.avatar.EquipAvatarItemRequest
import com.example.apptcc.avatar.GameMatchReport
import com.example.apptcc.avatar.GameRewardManager
import com.example.apptcc.avatar.ItemRarity
import com.example.apptcc.avatar.MatchPointsEarnedDto
import com.example.apptcc.avatar.PurchaseAvatarItemRequest
import com.example.apptcc.avatar.canonicalAvatarDrawableKey
import com.example.apptcc.avatar.toStickerTokens
import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress

class AvatarModuleTest {

    @Test
    fun avatarCategoriesAndRaritiesExposeExpectedDomainMetadata() {
        val categories = AvatarCategory.entries.toSet()
        assertEquals(
            setOf(
                AvatarCategory.CABELO,
                AvatarCategory.ROUPA,
                AvatarCategory.ACESSORIO_CABECA,
                AvatarCategory.OCULOS,
                AvatarCategory.CALCADO,
                AvatarCategory.CENARIO,
                AvatarCategory.PET
            ),
            categories
        )

        assertTrue(ItemRarity.COMUM.visualHighlightMultiplier < ItemRarity.RARO.visualHighlightMultiplier)
        assertTrue(ItemRarity.RARO.visualHighlightMultiplier < ItemRarity.EPICO.visualHighlightMultiplier)
        assertTrue(ItemRarity.EPICO.visualHighlightMultiplier < ItemRarity.LENDARIO.visualHighlightMultiplier)
        ItemRarity.entries.forEach { rarity ->
            assertTrue(rarity.pastelHighlightColor.alpha > 0f)
            assertTrue(rarity.pastelBorderColor.alpha > 0f)
        }
    }

    @Test
    fun fittingRoomTryOnEquipAndClearPreviewSyncOptimistically() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val equippedHair = AvatarShopItem(
                id = "hair_basic",
                name = "Cabelo Básico",
                category = AvatarCategory.CABELO,
                rarity = ItemRarity.COMUM,
                priceInPoints = 0,
                drawableResOrUrl = "res_hair_basic",
                zIndexLayer = 30
            )
            val ownedStarHair = AvatarShopItem(
                id = "hair_star",
                name = "Cabelo Estrelado",
                category = AvatarCategory.CABELO,
                rarity = ItemRarity.RARO,
                priceInPoints = 80,
                drawableResOrUrl = "res_hair_star",
                zIndexLayer = 30
            )
            val lockedCrown = AvatarShopItem(
                id = "head_crown",
                name = "Coroa Mágica",
                category = AvatarCategory.ACESSORIO_CABECA,
                rarity = ItemRarity.EPICO,
                priceInPoints = 150,
                drawableResOrUrl = "res_head_crown",
                zIndexLayer = 50
            )

            var capturedEquipRequest: EquipAvatarItemRequest? = null
            val equipCompletion = CompletableDeferred<Result<AvatarMutationResult>>()
            val fakeRepo = object : AvatarRepository {
                override suspend fun fetchConsolidatedState(
                    bearerToken: String,
                    childId: String
                ): Result<ConsolidatedAvatarState> = error("Não esperado")

                override suspend fun purchaseItem(
                    bearerToken: String,
                    request: PurchaseAvatarItemRequest
                ): Result<AvatarMutationResult> = error("Não esperado")

                override suspend fun equipItem(
                    bearerToken: String,
                    request: EquipAvatarItemRequest
                ): Result<AvatarMutationResult> {
                    capturedEquipRequest = request
                    return equipCompletion.await()
                }

                override suspend fun claimAchievementReward(
                    bearerToken: String,
                    request: ClaimAchievementRequest
                ): Result<ClaimAchievementResult> = error("Não esperado")
            }

            val vm = AvatarViewModel(
                repository = fakeRepo,
                scopeOverride = testScope,
                initialState = AvatarUiState(
                    achievementPointsBalance = 100,
                    unlockedItemIds = setOf("hair_basic", "hair_star"),
                    equippedItemsByCategory = mapOf(AvatarCategory.CABELO to "hair_basic"),
                    shopCatalog = listOf(equippedHair, ownedStarHair, lockedCrown)
                )
            )
            vm.bindSession(childId = "child-avatar-1", bearerToken = "tok-1")

            vm.selectCategory(AvatarCategory.ACESSORIO_CABECA)
            assertEquals(AvatarCategory.ACESSORIO_CABECA, vm.uiState.value.selectedCategory)

            vm.toggleTryOnOrEquip(lockedCrown)
            assertEquals("head_crown", vm.uiState.value.previewItemsByCategory[AvatarCategory.ACESSORIO_CABECA])
            assertNull(vm.uiState.value.equippedItemsByCategory[AvatarCategory.ACESSORIO_CABECA])
            assertTrue(vm.uiState.value.isInFittingRoomMode)
            assertEquals(
                listOf("hair_basic", "head_crown"),
                vm.uiState.value.displayedLayersSorted.map { it.id }
            )

            vm.clearPreview()
            assertTrue(vm.uiState.value.previewItemsByCategory.isEmpty())
            assertFalse(vm.uiState.value.isInFittingRoomMode)

            val lockedHair = AvatarShopItem(
                id = "hair_rainbow",
                name = "Cabelo Arco-Íris",
                category = AvatarCategory.CABELO,
                rarity = ItemRarity.EPICO,
                priceInPoints = 140,
                drawableResOrUrl = "res_hair_rainbow",
                zIndexLayer = 30
            )
            vm.toggleTryOnOrEquip(lockedHair)
            assertEquals("hair_rainbow", vm.uiState.value.previewItemsByCategory[AvatarCategory.CABELO])

            vm.toggleTryOnOrEquip(ownedStarHair)
            assertEquals("hair_star", vm.uiState.value.equippedItemsByCategory[AvatarCategory.CABELO])
            assertFalse(AvatarCategory.CABELO in vm.uiState.value.previewItemsByCategory)
            assertEquals("hair_star", capturedEquipRequest?.equippedItemsByCategory?.get("CABELO"))

            equipCompletion.complete(Result.success(AvatarMutationResult()))
            assertFalse(vm.uiState.value.isSyncing)
            assertEquals("hair_star", vm.uiState.value.equippedItemsByCategory[AvatarCategory.CABELO])
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun buyCurrentPreviewItemValidatesAchievementBalanceOptimisticPurchaseAndRollback() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val specialSuit = AvatarShopItem(
                id = "suit_solar",
                name = "Traje Solar",
                category = AvatarCategory.ROUPA,
                rarity = ItemRarity.LENDARIO,
                priceInPoints = 200,
                drawableResOrUrl = "res_suit_solar",
                zIndexLayer = 10,
                requiredAchievementId = "ach_math"
            )
            val glasses = AvatarShopItem(
                id = "glasses_cool",
                name = "Óculos Inventor",
                category = AvatarCategory.OCULOS,
                rarity = ItemRarity.RARO,
                priceInPoints = 120,
                drawableResOrUrl = "res_glasses",
                zIndexLayer = 40
            )
            val rocketShoes = AvatarShopItem(
                id = "shoes_rocket",
                name = "Botas Foguete",
                category = AvatarCategory.CALCADO,
                rarity = ItemRarity.EPICO,
                priceInPoints = 50,
                drawableResOrUrl = "res_shoes_rocket",
                zIndexLayer = 20
            )

            var shouldFailPurchase = false
            val purchaseGate = CompletableDeferred<Result<AvatarMutationResult>>()
            var useDeferredGate = true

            val fakeRepo = object : AvatarRepository {
                override suspend fun fetchConsolidatedState(
                    bearerToken: String,
                    childId: String
                ): Result<ConsolidatedAvatarState> = error("Não esperado")

                override suspend fun purchaseItem(
                    bearerToken: String,
                    request: PurchaseAvatarItemRequest
                ): Result<AvatarMutationResult> {
                    if (useDeferredGate) {
                        return purchaseGate.await()
                    }
                    return if (shouldFailPurchase) {
                        Result.failure(IOException("Falha de rede na compra"))
                    } else {
                        Result.success(AvatarMutationResult())
                    }
                }

                override suspend fun equipItem(
                    bearerToken: String,
                    request: EquipAvatarItemRequest
                ): Result<AvatarMutationResult> = Result.success(AvatarMutationResult())

                override suspend fun claimAchievementReward(
                    bearerToken: String,
                    request: ClaimAchievementRequest
                ): Result<ClaimAchievementResult> = error("Não esperado")
            }

            val incompleteMathAchievement = AchievementProgress(
                id = "ach_math",
                title = "Mestre dos Números",
                description = "Acerte 20 contas",
                rewardPoints = 100,
                currentProgress = 10,
                maxProgress = 20,
                isCompleted = false,
                isClaimed = false,
                iconName = "calculate"
            )

            val vm = AvatarViewModel(
                repository = fakeRepo,
                scopeOverride = testScope,
                initialState = AvatarUiState(
                    achievementPointsBalance = 90,
                    unlockedItemIds = emptySet(),
                    equippedItemsByCategory = emptyMap(),
                    shopCatalog = listOf(specialSuit, glasses, rocketShoes),
                    achievements = listOf(incompleteMathAchievement)
                )
            )
            vm.bindSession("child-1", "tok-1")

            vm.toggleTryOnOrEquip(specialSuit)
            vm.buyCurrentPreviewItem(specialSuit)
            assertEquals(90, vm.uiState.value.achievementPointsBalance)
            assertFalse("suit_solar" in vm.uiState.value.unlockedItemIds)
            assertTrue(vm.uiState.value.suggestOpenAchievementsPanel)
            assertTrue(vm.uiState.value.feedbackMessage.orEmpty().contains("Mestre dos Números"))

            vm.toggleTryOnOrEquip(glasses)
            vm.buyCurrentPreviewItem(glasses)
            assertEquals(90, vm.uiState.value.achievementPointsBalance)
            assertEquals(30, vm.uiState.value.missingPointsForAttemptedPurchase)
            assertTrue(vm.uiState.value.suggestOpenAchievementsPanel)
            assertTrue(vm.uiState.value.feedbackMessage.orEmpty().contains("30 pontos"))

            vm.toggleTryOnOrEquip(rocketShoes)
            assertEquals("shoes_rocket", vm.uiState.value.previewItemsByCategory[AvatarCategory.CALCADO])

            vm.buyCurrentPreviewItem(rocketShoes)
            assertEquals(40, vm.uiState.value.achievementPointsBalance)
            assertTrue("shoes_rocket" in vm.uiState.value.unlockedItemIds)
            assertEquals("shoes_rocket", vm.uiState.value.equippedItemsByCategory[AvatarCategory.CALCADO])
            assertFalse(AvatarCategory.CALCADO in vm.uiState.value.previewItemsByCategory)
            assertEquals(rocketShoes, vm.uiState.value.purchaseAnimationEvent)

            vm.consumePurchaseAnimationEvent()
            assertNull(vm.uiState.value.purchaseAnimationEvent)

            purchaseGate.complete(Result.success(AvatarMutationResult(achievementPointsBalance = 40)))
            assertEquals(40, vm.uiState.value.achievementPointsBalance)

            useDeferredGate = false
            shouldFailPurchase = true
            val cheapPet = AvatarShopItem(
                id = "pet_cat",
                name = "Gatinho Curioso",
                category = AvatarCategory.PET,
                rarity = ItemRarity.COMUM,
                priceInPoints = 30,
                drawableResOrUrl = "res_pet_cat",
                zIndexLayer = 60
            )
            vm.toggleTryOnOrEquip(cheapPet)
            vm.buyCurrentPreviewItem(cheapPet)
            assertEquals(40, vm.uiState.value.achievementPointsBalance)
            assertFalse("pet_cat" in vm.uiState.value.unlockedItemIds)
            assertNull(vm.uiState.value.equippedItemsByCategory[AvatarCategory.PET])
            assertEquals("pet_cat", vm.uiState.value.previewItemsByCategory[AvatarCategory.PET])
            assertNull(vm.uiState.value.purchaseAnimationEvent)
            assertEquals("Falha de rede na compra", vm.uiState.value.feedbackMessage)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun claimAchievementRewardUpdatesBalanceOptimisticallyAndPersists() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val claimGate = CompletableDeferred<Result<ClaimAchievementResult>>()
            var capturedClaimRequest: ClaimAchievementRequest? = null

            val fakeRepo = object : AvatarRepository {
                override suspend fun fetchConsolidatedState(
                    bearerToken: String,
                    childId: String
                ): Result<ConsolidatedAvatarState> = error("Não esperado")

                override suspend fun purchaseItem(
                    bearerToken: String,
                    request: PurchaseAvatarItemRequest
                ): Result<AvatarMutationResult> = error("Não esperado")

                override suspend fun equipItem(
                    bearerToken: String,
                    request: EquipAvatarItemRequest
                ): Result<AvatarMutationResult> = error("Não esperado")

                override suspend fun claimAchievementReward(
                    bearerToken: String,
                    request: ClaimAchievementRequest
                ): Result<ClaimAchievementResult> {
                    capturedClaimRequest = request
                    return claimGate.await()
                }
            }

            val completedAch = AchievementProgress(
                id = "ach_reader",
                title = "Leitor Curioso",
                description = "Leia 5 contos",
                rewardPoints = 100,
                currentProgress = 5,
                maxProgress = 5,
                isCompleted = true,
                isClaimed = false,
                iconName = "menu_book"
            )

            val vm = AvatarViewModel(
                repository = fakeRepo,
                scopeOverride = testScope,
                initialState = AvatarUiState(
                    achievementPointsBalance = 50,
                    achievements = listOf(completedAch)
                )
            )
            vm.bindSession("child-claim-1", "tok-claim")

            vm.claimAchievementReward("ach_reader")
            assertEquals(150, vm.uiState.value.achievementPointsBalance)
            assertTrue(vm.uiState.value.achievements.first().isClaimed)
            assertEquals(100, vm.uiState.value.rewardClaimAnimationPoints)
            assertEquals("ach_reader", capturedClaimRequest?.achievementId)

            vm.consumeRewardClaimAnimation()
            assertNull(vm.uiState.value.rewardClaimAnimationPoints)

            claimGate.complete(
                Result.success(
                    ClaimAchievementResult(
                        achievementId = "ach_reader",
                        rewardPointsAwarded = 100,
                        achievementPointsBalance = 150
                    )
                )
            )
            assertEquals(150, vm.uiState.value.achievementPointsBalance)
            assertFalse(vm.uiState.value.isSyncing)

            vm.claimAchievementReward("ach_reader")
            assertEquals(150, vm.uiState.value.achievementPointsBalance)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun defaultAvatarRepositorySyncsAllEndpointsAndRefreshesExpiredToken() = runBlocking {
        val authHeaders = mutableListOf<String?>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

        server.createContext("/api/avatar/state/child-99") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            authHeaders.add(auth)
            if (authHeaders.size == 1) {
                val unauthorized = """{"success":false,"message":"Expirado"}""".toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(401, unauthorized.size.toLong())
                exchange.responseBody.use { it.write(unauthorized) }
            } else {
                val ok = """
                    {
                      "success": true,
                      "data": {
                        "alunoId": "child-99",
                        "achievementPointsBalance": 240,
                        "unlockedItemIds": ["cabelo_explorador", "oculos_inventor"],
                        "equippedItemsByCategory": {
                          "CABELO": "cabelo_explorador",
                          "OCULOS": "oculos_inventor"
                        },
                        "shopCatalog": [
                          {
                            "id": "oculos_inventor",
                            "name": "Óculos de Inventor",
                            "category": "OCULOS",
                            "rarity": "RARO",
                            "priceInPoints": 70,
                            "drawableResOrUrl": "avatar_glasses_inventor",
                            "zIndexLayer": 40
                          }
                        ],
                        "achievements": [
                          {
                            "id": "ach_1",
                            "title": "Primeira Vitória",
                            "description": "Conclua 1 jogo",
                            "rewardPoints": 50,
                            "currentProgress": 1,
                            "maxProgress": 1,
                            "isCompleted": true,
                            "isClaimed": false,
                            "iconName": "star"
                          }
                        ]
                      }
                    }
                """.trimIndent().toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, ok.size.toLong())
                exchange.responseBody.use { it.write(ok) }
            }
        }

        server.createContext("/api/avatar/shop/buy") { exchange ->
            val body = exchange.requestBody.bufferedReader().use { it.readText() }
            assertTrue(body.contains("\"alunoId\":\"child-99\""))
            assertTrue(body.contains("\"itemId\":\"pet_corujinha\""))
            val ok = """
                {
                  "success": true,
                  "data": {
                    "achievementPointsBalance": 80,
                    "unlockedItemIds": ["cabelo_explorador", "oculos_inventor", "pet_corujinha"],
                    "equippedItemsByCategory": {
                      "PET": "pet_corujinha"
                    },
                    "cindyCelebration": {
                      "trigger": "RARE_ITEM_UNLOCKED",
                      "text": "Ficou incrível! Esse acessório raro combinou super bem com o seu avatar!",
                      "audioHash": "1234567890abcdef1234567890abcdef1234567890abcdef1234567890abcdef"
                    }
                  }
                }
            """.trimIndent().toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, ok.size.toLong())
            exchange.responseBody.use { it.write(ok) }
        }

        server.createContext("/api/avatar/equip") { exchange ->
            val body = exchange.requestBody.bufferedReader().use { it.readText() }
            assertTrue(body.contains("\"OCULOS\":\"oculos_inventor\""))
            val ok = """
                {
                  "success": true,
                  "data": {
                    "equippedItemsByCategory": {
                      "OCULOS": "oculos_inventor"
                    }
                  }
                }
            """.trimIndent().toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, ok.size.toLong())
            exchange.responseBody.use { it.write(ok) }
        }

        server.createContext("/api/avatar/achievements/claim") { exchange ->
            val body = exchange.requestBody.bufferedReader().use { it.readText() }
            assertTrue(body.contains("\"alunoId\":\"child-99\""))
            assertTrue(body.contains("\"achievementId\":\"ach_1\""))
            val ok = """
                {
                  "success": true,
                  "data": {
                    "achievementId": "ach_1",
                    "rewardPointsAwarded": 50,
                    "achievementPointsBalance": 130,
                    "cindyCelebration": {
                      "trigger": "ACHIEVEMENT_CLAIMED",
                      "text": "Uau, você desbloqueou uma nova conquista! Suas estrelas já estão brilhando na carteira!",
                      "audioHash": "abcdef1234567890abcdef1234567890abcdef1234567890abcdef1234567890"
                    }
                  }
                }
            """.trimIndent().toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, ok.size.toLong())
            exchange.responseBody.use { it.write(ok) }
        }

        server.start()
        try {
            val retrofit = Retrofit.Builder()
                .baseUrl("http://127.0.0.1:${server.address.port}/")
                .client(OkHttpClient())
                .addConverterFactory(AiFeedbackNetworkModule.json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(AvatarApiService::class.java)

            val repository = DefaultAvatarRepository(
                apiService = retrofit,
                ioDispatcher = Dispatchers.Unconfined,
                tokenRefresher = { "renewed-token" }
            )

            val consolidated = repository.fetchConsolidatedState("expired-token", "child-99").getOrThrow()
            assertEquals(listOf("Bearer expired-token", "Bearer renewed-token"), authHeaders)
            assertEquals(240, consolidated.achievementPointsBalance)
            assertEquals("oculos_inventor", consolidated.equippedItemsByCategory[AvatarCategory.OCULOS])
            assertEquals(1, consolidated.shopCatalog.size)
            assertEquals(1, consolidated.achievements.size)

            val purchase = repository.purchaseItem(
                "renewed-token",
                PurchaseAvatarItemRequest("child-99", "pet_corujinha", "PET", true)
            ).getOrThrow()
            assertEquals(80, purchase.achievementPointsBalance)
            assertEquals("pet_corujinha", purchase.equippedItemsByCategory?.get(AvatarCategory.PET))
            assertEquals("RARE_ITEM_UNLOCKED", purchase.cindyCelebration?.trigger)

            val equip = repository.equipItem(
                "renewed-token",
                EquipAvatarItemRequest("child-99", mapOf("OCULOS" to "oculos_inventor"))
            ).getOrThrow()
            assertEquals("oculos_inventor", equip.equippedItemsByCategory?.get(AvatarCategory.OCULOS))

            val claim = repository.claimAchievementReward(
                "renewed-token",
                ClaimAchievementRequest("child-99", "ach_1")
            ).getOrThrow()
            assertEquals(130, claim.achievementPointsBalance)
            assertEquals(50, claim.rewardPointsAwarded)
            assertEquals("ACHIEVEMENT_CLAIMED", claim.cindyCelebration?.trigger)
            assertNotNull(claim)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun cindyAvatarBannerTriggersOnlyForAchievementClaimsAndRareEpicLegendaryPurchases() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val hashA = CindyAvatarPraiseCatalog.computeTtsAudioHash(
                "  Boa   jogada! Seu progresso está lindo de ver!  "
            )
            val hashB = CindyAvatarPraiseCatalog.computeTtsAudioHash(
                "boa jogada! seu progresso está lindo de ver!"
            )
            assertEquals(64, hashA.length)
            assertEquals(hashA, hashB)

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

            val commonItem = AvatarShopItem(
                id = "item_comum",
                name = "Tênis Simples",
                category = AvatarCategory.CALCADO,
                rarity = ItemRarity.COMUM,
                priceInPoints = 10,
                drawableResOrUrl = "res_common",
                zIndexLayer = 20
            )
            val rareItem = AvatarShopItem(
                id = "item_raro",
                name = "Óculos Azul",
                category = AvatarCategory.OCULOS,
                rarity = ItemRarity.RARO,
                priceInPoints = 20,
                drawableResOrUrl = "res_rare",
                zIndexLayer = 30
            )
            val epicItem = AvatarShopItem(
                id = "item_epico",
                name = "Coroa Mágica",
                category = AvatarCategory.ACESSORIO_CABECA,
                rarity = ItemRarity.EPICO,
                priceInPoints = 30,
                drawableResOrUrl = "res_epic",
                zIndexLayer = 50
            )
            val legendaryItem = AvatarShopItem(
                id = "item_lendario",
                name = "Pet Estelar",
                category = AvatarCategory.PET,
                rarity = ItemRarity.LENDARIO,
                priceInPoints = 40,
                drawableResOrUrl = "res_legendary",
                zIndexLayer = 60
            )
            val claimableAchievement = AchievementProgress(
                id = "ach_star",
                title = "Estrela do Dia",
                description = "Conclua 1 atividade",
                rewardPoints = 50,
                currentProgress = 1,
                maxProgress = 1,
                isCompleted = true,
                isClaimed = false,
                iconName = "star"
            )

            val vm = AvatarViewModel(
                repository = fakeRepo,
                scopeOverride = testScope,
                initialState = AvatarUiState(
                    achievementPointsBalance = 200,
                    shopCatalog = listOf(commonItem, rareItem, epicItem, legendaryItem),
                    achievements = listOf(claimableAchievement)
                )
            )
            vm.bindSession("child-cindy-1", "tok-cindy-1")

            vm.buyCurrentPreviewItem(commonItem)
            assertNull(vm.uiState.value.cindyBannerEvent)

            vm.buyCurrentPreviewItem(rareItem)
            val rareBanner = requireNotNull(vm.uiState.value.cindyBannerEvent)
            assertEquals(CindyAvatarTriggerType.RARE_ITEM_PURCHASED, rareBanner.triggerType)
            assertEquals(64, rareBanner.audioHash.length)

            vm.dismissCindyBanner()
            assertNull(vm.uiState.value.cindyBannerEvent)

            vm.buyCurrentPreviewItem(epicItem)
            val epicBanner = requireNotNull(vm.uiState.value.cindyBannerEvent)
            assertEquals(CindyAvatarTriggerType.RARE_ITEM_PURCHASED, epicBanner.triggerType)

            vm.buyCurrentPreviewItem(legendaryItem)
            val legendaryBanner = requireNotNull(vm.uiState.value.cindyBannerEvent)
            assertTrue(legendaryBanner.eventId > epicBanner.eventId)

            vm.claimAchievementReward("ach_star")
            val claimBanner = requireNotNull(vm.uiState.value.cindyBannerEvent)
            assertEquals(CindyAvatarTriggerType.ACHIEVEMENT_CLAIMED, claimBanner.triggerType)
            assertTrue(claimBanner.eventId > legendaryBanner.eventId)
            assertEquals(64, claimBanner.audioHash.length)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun avatarSeedLoaderReadsJsonAssetAndMergesStudentApiProgress() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val seedFile = listOf(
                File("src/main/assets/ludiko_avatar_achievements_seed.json"),
                File("app/src/main/assets/ludiko_avatar_achievements_seed.json")
            ).first { it.isFile }

            val seedBundle = seedFile.inputStream().use(AvatarSeedLoader::loadFromStream)
            assertEquals("1.0.0", seedBundle.version)
            assertEquals("Ludiko", seedBundle.project)
            assertEquals(100, seedBundle.economyConfig.initialBalance)
            assertEquals(20, seedBundle.shopCatalog.size)
            assertEquals(10, seedBundle.achievements.size)
            assertEquals(4, seedBundle.rarityVisualStyles.size)
            assertEquals(
                "item_cenario_quarto_estudos",
                seedBundle.defaultEquippedItemsByCategory[AvatarCategory.CENARIO]
            )
            assertEquals(
                "item_roupa_camiseta_pastel",
                seedBundle.defaultEquippedItemsByCategory[AvatarCategory.ROUPA]
            )
            assertEquals(
                "item_cabelo_basico_curto",
                seedBundle.defaultEquippedItemsByCategory[AvatarCategory.CABELO]
            )
            assertEquals(
                "item_calcado_tenis_branco",
                seedBundle.defaultEquippedItemsByCategory[AvatarCategory.CALCADO]
            )

            val fakeRepo = object : AvatarRepository {
                override suspend fun fetchConsolidatedState(
                    bearerToken: String,
                    childId: String
                ): Result<ConsolidatedAvatarState> = Result.success(
                    ConsolidatedAvatarState(
                        childId = childId,
                        achievementPointsBalance = 340,
                        unlockedItemIds = setOf("item_oculos_estrelas", "item_pet_corujinha_sabia"),
                        equippedItemsByCategory = mapOf(
                            AvatarCategory.ROUPA to "item_roupa_jardineira_artista",
                            AvatarCategory.PET to "item_pet_corujinha_sabia"
                        ),
                        shopCatalog = emptyList(),
                        achievements = listOf(
                            AchievementProgress(
                                id = "ach_primeiros_passos",
                                title = "",
                                description = "",
                                rewardPoints = 0,
                                currentProgress = 1,
                                maxProgress = 1,
                                isCompleted = true,
                                isClaimed = false,
                                iconName = ""
                            ),
                            AchievementProgress(
                                id = "ach_soma_rapida",
                                title = "",
                                description = "",
                                rewardPoints = 0,
                                currentProgress = 15,
                                maxProgress = 15,
                                isCompleted = true,
                                isClaimed = true,
                                iconName = ""
                            )
                        )
                    )
                )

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

            val vm = AvatarViewModel(
                repository = fakeRepo,
                scopeOverride = testScope,
                seedBundle = seedBundle
            )
            assertEquals(100, vm.uiState.value.achievementPointsBalance)
            assertEquals(20, vm.uiState.value.shopCatalog.size)
            assertEquals(10, vm.uiState.value.achievements.size)

            vm.loadAvatarState(childId = "child-seed-merge", bearerToken = "tok-seed")
            val merged = vm.uiState.value
            assertEquals(340, merged.achievementPointsBalance)
            assertEquals(20, merged.shopCatalog.size)
            assertEquals(10, merged.achievements.size)
            assertTrue("item_roupa_camiseta_pastel" in merged.unlockedItemIds)
            assertTrue("item_oculos_estrelas" in merged.unlockedItemIds)
            assertTrue("item_roupa_jardineira_artista" in merged.unlockedItemIds)
            assertEquals(
                "item_roupa_jardineira_artista",
                merged.equippedItemsByCategory[AvatarCategory.ROUPA]
            )
            assertEquals(
                "item_cabelo_basico_curto",
                merged.equippedItemsByCategory[AvatarCategory.CABELO]
            )
            assertEquals(
                "item_pet_corujinha_sabia",
                merged.equippedItemsByCategory[AvatarCategory.PET]
            )

            val mergedLettersAch = merged.achievements.first { it.id == "ach_primeiros_passos" }
            assertEquals("Explorador das Letras", mergedLettersAch.title)
            assertEquals(100, mergedLettersAch.rewardPoints)
            assertTrue(mergedLettersAch.isCompleted)
            assertFalse(mergedLettersAch.isClaimed)
            assertEquals(1, merged.claimableAchievementsCount)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun gameRewardManagerEvaluatesOptimisticallyOfflineAndNavigatesToAvatarHighlight() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val seedFile = listOf(
                File("src/main/assets/ludiko_avatar_achievements_seed.json"),
                File("app/src/main/assets/ludiko_avatar_achievements_seed.json")
            ).first { it.isFile }
            val seedBundle = seedFile.inputStream().use(AvatarSeedLoader::loadFromStream)

            var offlineMode = true
            val submittedRequests = mutableListOf<CompleteMatchApiRequest>()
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

                override suspend fun completeMatch(
                    bearerToken: String,
                    request: CompleteMatchApiRequest
                ): Result<CompleteMatchDataDto> {
                    if (offlineMode) {
                        return Result.failure(IOException("Sem rede no momento"))
                    }
                    submittedRequests.add(request)
                    return Result.success(
                        CompleteMatchDataDto(
                            matchPointsEarned = MatchPointsEarnedDto(
                                base = 15,
                                threeStarsBonus = 10,
                                streakBonus = 25,
                                totalAdded = 50
                            ),
                            newAchievementPointsBalance = 175,
                            currentStreakDays = 2
                        )
                    )
                }
            }

            var fakeNowMillis = 1_794_916_800_000L
            val manager = GameRewardManager(
                repository = fakeRepo,
                scope = testScope,
                seedBundle = seedBundle,
                clockEpochMillis = { fakeNowMillis }
            )
            manager.bindSession("aluno-offline-1", "tok-offline")

            manager.submitMatchAndEvaluate(
                GameMatchReport(
                    subject = "Português",
                    gameTag = "ALFABETIZACAO_SILABAS",
                    starsEarned = 3,
                    correctAnswersCount = 10,
                    fastBonusAnswersCount = 4,
                    mistakesCount = 0,
                    durationSeconds = 52
                )
            )

            val offlineUi = manager.rewardState.value
            assertTrue(offlineUi.isVisible)
            assertEquals(15, offlineUi.basePoints)
            assertEquals(10, offlineUi.threeStarsBonus)
            assertEquals(0, offlineUi.streakBonus)
            assertEquals(125, offlineUi.updatedWalletBalance)
            assertEquals(1, offlineUi.newlyUnlockedAchievements.size)
            val unlocked = offlineUi.newlyUnlockedAchievements.first()
            assertEquals("ach_primeiros_passos", unlocked.id)
            assertEquals("Explorador das Letras", unlocked.title)
            assertEquals(100, unlocked.rewardPoints)
            assertEquals("item_pet_corujinha_sabia", unlocked.unlockedItemId)
            assertEquals("Corujinha Filó", unlocked.unlockedItemName)
            assertEquals(1, manager.pendingOfflineCount())

            val avatarVm = AvatarViewModel(
                repository = fakeRepo,
                scopeOverride = testScope,
                seedBundle = seedBundle
            )
            avatarVm.applyNavigationHighlight(
                achievementId = unlocked.id,
                previewItemId = unlocked.unlockedItemId,
                localSnapshot = manager.snapshotForStudent("aluno-offline-1")
            )
            assertEquals(125, avatarVm.uiState.value.achievementPointsBalance)
            assertEquals(AvatarCategory.PET, avatarVm.uiState.value.selectedCategory)
            assertEquals(
                "item_pet_corujinha_sabia",
                avatarVm.uiState.value.previewItemsByCategory[AvatarCategory.PET]
            )
            assertTrue(avatarVm.uiState.value.suggestOpenAchievementsPanel)
            assertTrue(
                avatarVm.uiState.value.achievements
                    .first { it.id == "ach_primeiros_passos" }
                    .isClaimable
            )

            offlineMode = false
            fakeNowMillis += 86_400_000L
            manager.submitMatchAndEvaluate(
                GameMatchReport(
                    subject = "Matemática",
                    gameTag = "SOMA_MENTAL",
                    starsEarned = 3,
                    correctAnswersCount = 8,
                    fastBonusAnswersCount = 5,
                    mistakesCount = 0,
                    durationSeconds = 40
                )
            )
            assertEquals(0, manager.pendingOfflineCount())
            assertEquals(2, submittedRequests.size)
            assertEquals(25, manager.rewardState.value.streakBonus)
            assertEquals(175, manager.rewardState.value.updatedWalletBalance)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun avatarDesignTokensMeetHighContrastAndSupportAllTwentySeedKeys() {
        assertTrue(wcagContrastRatio(AvatarDesignTokens.PlumInk, AvatarDesignTokens.PaperCream) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.PlumInk, AvatarDesignTokens.SoftSand) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.PlumInkMuted, AvatarDesignTokens.PaperCream) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.PlumInkMuted, AvatarDesignTokens.SoftSand) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.MeadowGreenInk, AvatarDesignTokens.MeadowGreenTint) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.BerryPlumInk, AvatarDesignTokens.BerryPlumTint) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.LockAmberInk, AvatarDesignTokens.LockAmberBg) >= 7.0)
        assertTrue(wcagContrastRatio(AvatarDesignTokens.TangerineInk, AvatarDesignTokens.TangerineTint) >= 7.0)

        ItemRarity.entries.forEach { rarity ->
            val tokens = rarity.toStickerTokens()
            assertTrue(tokens.label.isNotBlank())
            assertTrue(wcagContrastRatio(tokens.textColor, tokens.backgroundColor) >= 7.0)
            assertTrue(wcagContrastRatio(tokens.textColor, tokens.badgeFillColor) >= 7.0)
        }

        val seedFile = listOf(
            File("src/main/assets/ludiko_avatar_achievements_seed.json"),
            File("app/src/main/assets/ludiko_avatar_achievements_seed.json")
        ).first { it.isFile }
        val seedBundle = seedFile.inputStream().use(AvatarSeedLoader::loadFromStream)
        val keys = seedBundle.shopCatalog.map { it.drawableResOrUrl }
        assertEquals(20, keys.size)
        assertEquals(20, keys.toSet().size)
        keys.forEach { key ->
            assertEquals(key, canonicalAvatarDrawableKey(key))
        }
    }

    private fun wcagContrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double = if (v <= 0.03928f) {
            v / 12.92
        } else {
            ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
