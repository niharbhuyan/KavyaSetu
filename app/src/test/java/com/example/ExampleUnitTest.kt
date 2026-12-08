package com.example

import com.example.data.model.PromptLibraryData
import com.example.data.model.PromptMood
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun promptLibrary_containsAllMoodsAndValidData() {
    val allPrompts = PromptLibraryData.prompts
    assertTrue("Should have at least 20 prompts in library", allPrompts.size >= 20)

    // Verify all moods are populated
    for (mood in PromptMood.entries) {
      val promptsForMood = PromptLibraryData.getPromptsByMood(mood)
      assertTrue("Mood ${mood.name} should have prompts", promptsForMood.isNotEmpty())
      promptsForMood.forEach { prompt ->
        assertTrue("Prompt title must not be blank", prompt.title.isNotBlank())
        assertTrue("Prompt text must not be blank", prompt.promptText.isNotBlank())
        assertEquals(mood, prompt.mood)
        assertEquals(mood.emotionCode, prompt.emotionCode)
      }
    }

    // Verify search filtering
    val rainResults = PromptLibraryData.searchPrompts("rain", null)
    assertTrue("Search for 'rain' should find matching prompts", rainResults.isNotEmpty())

    val loveRainResults = PromptLibraryData.searchPrompts("rain", PromptMood.LOVE)
    assertTrue("Search for 'rain' in LOVE mood should return results", loveRainResults.isNotEmpty())
    assertEquals(PromptMood.LOVE, loveRainResults.first().mood)
  }

  @Test
  fun kaviDarbar_containsTrilingualMastersAndSignatureCouplets() {
    val poets = com.example.ui.components.KaviDarbarRepository.masterPoets
    assertTrue("Should have at least 8 classical and regional master poets", poets.size >= 8)
    assertTrue("Should include Hindi/Urdu masters", poets.any { it.languageCode == "hindi" })
    assertTrue("Should include Odia classical masters", poets.any { it.languageCode == "odia" })
    assertTrue("Should include English/World masters", poets.any { it.languageCode == "english" })
    poets.forEach { poet ->
      assertTrue(poet.fullName.isNotBlank())
      assertTrue(poet.signatureCouplet.isNotBlank())
      assertTrue(poet.signatureTranslation.isNotBlank())
    }
  }

  @Test
  fun chhandaBahrAcademy_analyzesLaghuGuruProsodyAndMatchesMeters() {
    val line = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले"
    val tokens = com.example.ui.components.ChhandaBahrAcademyEngine.analyzeLineProsody(line)
    assertTrue("Prosody tokens should not be empty", tokens.isNotEmpty())
    val totalMatras = tokens.sumOf { it.matraWeight }
    assertTrue("Total matras should be positive", totalMatras > 10)
    val matchLabel = com.example.ui.components.ChhandaBahrAcademyEngine.matchClosestMeter(24)
    assertTrue(matchLabel.contains("Doha"))
    assertEquals(5, com.example.ui.components.ChhandaBahrAcademyEngine.lessons.size)
    assertEquals(4, com.example.ui.components.ChhandaBahrAcademyEngine.quizQuestions.size)
  }

  @Test
  fun kavyaYatraAndRituChakra_provideHeritageLandmarksAndSeasonalCuration() {
    val landmarks = com.example.ui.components.KavyaYatraAtlas.landmarks
    assertEquals(6, landmarks.size)
    assertTrue(landmarks.any { it.cityAndRegion.contains("Odisha") })
    assertTrue(landmarks.any { it.cityAndRegion.contains("Delhi") })

    val currentSeason = com.example.ui.components.RituChakraManager.resolveCurrentSeason()
    assertNotNull(currentSeason)
    assertTrue(currentSeason.signatureCouplet.isNotBlank())
  }

  @Test
  fun rhymeCoachAndWordLookup_analyzeQafiyaRadifAndDefineClassicalWords() {
    val analysis = com.example.util.RhymeCoachEngine.analyzeCouple(
      line1Raw = "Hazaaron khwahishein aisi ki har khwahish pe dam nikle",
      line2Raw = "Bahut nikle mere armaan lekin phir bhi kam nikle"
    )
    assertTrue("Radif 'nikle' should match", analysis.radifAligned)
    assertTrue("Syllables for line 1 should be positive", analysis.line1Syllables > 5)
    assertTrue("Meter score should be >= 60", analysis.meterBalanceScore >= 60)

    val tokens = com.example.util.WordLookupEngine.extractTappableWords("दिल में इश्क़ और महफ़िल में सुख़न")
    assertTrue("Should extract tappable poetic words", tokens.contains("इश्क़"))
    val entry = com.example.util.WordLookupEngine.quickOfflineMatch("इश्क़")
    assertNotNull("Built-in lexicon should resolve इश्क़ offline", entry)
    assertEquals("Ishq", entry?.transliteration)
  }
}


