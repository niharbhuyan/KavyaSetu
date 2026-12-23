package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FavoriteCollectionsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FavoriteCollectionsRobolectricTest {

    @Test
    fun serializeDeserializeRoundTripPreservesFoldersAndIds() {
        val created = FavoriteCollectionsManager.addCollectionToList(
            current = emptyList(),
            name = "Late Night",
            idProvider = { "col_1" }
        )
        val withPoem = FavoriteCollectionsManager.togglePoemInCollectionList(
            current = created,
            collectionId = "col_1",
            shayariId = "fav_2"
        )

        val roundTripped = FavoriteCollectionsManager.deserialize(
            FavoriteCollectionsManager.serialize(withPoem)
        )

        assertEquals(1, roundTripped.size)
        assertEquals("col_1", roundTripped.first().id)
        assertEquals("Late Night", roundTripped.first().name)
        assertEquals(setOf("fav_2"), roundTripped.first().shayariIds)
    }

    @Test
    fun managerPersistsCreateToggleAndDeleteInSharedPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FavoriteCollectionsManager.initialize(context)

        val created = FavoriteCollectionsManager.createCollection(context, "Monsoon Verses")
        assertNotNull(created)
        val folderId = created!!.id

        FavoriteCollectionsManager.togglePoemInCollection(context, folderId, "poem_101")
        assertTrue(FavoriteCollectionsManager.getCollectionsForPoem("poem_101").any { it.id == folderId })

        FavoriteCollectionsManager.togglePoemInCollection(context, folderId, "poem_101")
        assertTrue(FavoriteCollectionsManager.getCollectionsForPoem("poem_101").none { it.id == folderId })

        FavoriteCollectionsManager.deleteCollection(context, folderId)
        assertTrue(FavoriteCollectionsManager.collections.value.none { it.id == folderId })
    }
}
