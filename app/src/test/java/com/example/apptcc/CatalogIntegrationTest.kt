package com.example.apptcc

import com.example.apptcc.avatar.AvatarCategory
import com.example.apptcc.avatar.AvatarSeedLoader
import com.example.apptcc.avatar.GameRewardManager
import com.example.apptcc.avatar.resolveAvatarDrawableKeys
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogIntegrationTest {

    private fun resolveAssetsDir(): File {
        val candidates = listOf(
            File("src/main/assets/jogos"),
            File("app/src/main/assets/jogos")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun bundledManifestContainsAllFiftyGamesAndOfflineAssets() {
        val assetsDir = resolveAssetsDir()
        val manifestFile = File(assetsDir, "games-manifest.json")
        assertTrue(manifestFile.exists())
        val games = Json.parseToJsonElement(manifestFile.readText())
            .jsonObject
            .getValue("jogos")
            .jsonArray
        assertEquals(50, games.size)

        val countsByYear = mutableMapOf<String, Int>()
        val seenSlugs = mutableSetOf<String>()

        games.forEach { element ->
            val item = element.jsonObject
            val slug = item.getValue("slug").jsonPrimitive.content
            val year = item.getValue("ano_escolar").jsonPrimitive.content
            val route = item.getValue("rota_web").jsonPrimitive.content
            assertTrue(seenSlugs.add(slug))
            assertTrue(File(assetsDir, route).exists())
            countsByYear[year] = (countsByYear[year] ?: 0) + 1
        }

        listOf("1ano", "2ano", "3ano", "4ano", "5ano").forEach { year ->
            assertEquals(10, countsByYear[year])
        }

        assertTrue(File(assetsDir, "ludiko-theme.css").exists())
        assertTrue(File(assetsDir, "fonts/baloo2_regular.ttf").exists())
        assertTrue(File(assetsDir, "fonts/baloo2_medium.ttf").exists())
        assertTrue(File(assetsDir, "fonts/baloo2_semibold.ttf").exists())
        assertTrue(File(assetsDir, "fonts/baloo2_bold.ttf").exists())
    }

    @Test
    fun rewardManagerMapsAllThirdFourthAndFifthYearSlugsToValidSubjectsAndTags() {
        val validSubjects = setOf("Português", "Matemática", "Ciências", "História e Geografia")
        val validTags = setOf(
            "ALFABETIZACAO_SILABAS",
            "SOMA_MENTAL",
            "HABITATS_SERES_VIVOS",
            "CONSTRUCAO_PALAVRAS",
            "FORMAS_GEOMETRICAS",
            "REGIOES_BRASIL",
            "TABUADA_DIVISAO",
            "SUSTENTABILIDADE_AGUA"
        )
        val slugs = listOf(
            "3ano-port1", "3ano-port2", "3ano-port3",
            "3ano-mat1", "3ano-mat2", "3ano-mat3",
            "3ano-gel1", "3ano-gel2", "3ano-gel3",
            "4ano-gl1", "4ano-gl2", "4ano-gl3",
            "4ano-gm1", "4ano-gm2", "4ano-gm3",
            "4ano-gc1", "4ano-gc2", "4ano-gc3",
            "5ano-gl1", "5ano-gl2", "5ano-gl3",
            "5ano-gm1", "5ano-gm2", "5ano-gm3",
            "5ano-gc1", "5ano-gc2", "5ano-gc3"
        )
        slugs.forEach { slug ->
            val (subject, tag) = GameRewardManager.mapSlugToSubjectAndTag(slug)
            assertTrue(subject in validSubjects)
            assertTrue(tag in validTags)
        }
        assertEquals("Português" to "CONSTRUCAO_PALAVRAS", GameRewardManager.mapSlugToSubjectAndTag("3ano-port1"))
        assertEquals("Matemática" to "TABUADA_DIVISAO", GameRewardManager.mapSlugToSubjectAndTag("4ano-gm1"))
        assertEquals("Ciências" to "HABITATS_SERES_VIVOS", GameRewardManager.mapSlugToSubjectAndTag("5ano-gc1"))
        assertEquals("História e Geografia" to "REGIOES_BRASIL", GameRewardManager.mapSlugToSubjectAndTag("5ano-gc3"))
    }

    @Test
    fun avatarDrawableResolutionOrdersEquippedCustomLayersFromSeedCatalog() {
        val seed = AvatarSeedLoader.loadBundledOrFallback()
        val equipped = mapOf(
            AvatarCategory.CENARIO to "item_cenario_estacao_espacial",
            AvatarCategory.ROUPA to "item_roupa_astronauta_pastel",
            AvatarCategory.CABELO to "item_cabelo_aventureiro",
            AvatarCategory.OCULOS to "item_oculos_leitura_menta",
            AvatarCategory.ACESSORIO_CABECA to "item_cabeca_coroa_tabuada"
        )
        val keys = resolveAvatarDrawableKeys(equipped, seed.shopCatalog)
        assertEquals("bg_stage_galaxy_observatory", keys.first())
        assertTrue(keys.contains("avatar_outfit_pastel_astronaut"))
        assertTrue(keys.contains("avatar_hair_explorer_band"))
        assertTrue(keys.contains("avatar_glasses_mint_round"))
        assertEquals("avatar_hat_golden_math_crown", keys.last())
    }

    @Test
    fun avatarDrawableResolutionFallsBackToDefaultsWhenEmpty() {
        val keys = resolveAvatarDrawableKeys(emptyMap())
        assertTrue(keys.size >= 4)
        assertTrue(keys.first().contains("bg"))
    }
}
