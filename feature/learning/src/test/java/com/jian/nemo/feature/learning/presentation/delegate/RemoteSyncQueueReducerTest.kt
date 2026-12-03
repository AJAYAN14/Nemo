package com.jian.nemo.feature.learning.presentation.delegate

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteSyncQueueReducerTest {

    @Test
    fun `removing item before currentIndex shifts index left to keep current card`() {
        val list = listOf("A", "B", "C", "D")
        val result = RemoteQueueReducer.removeNonCurrentItem(
            list = list,
            currentIndex = 2, // "C"
            removeIndex = 0   // "A"
        )

        assertEquals(listOf("B", "C", "D"), result.updatedList)
        assertEquals(1, result.updatedIndex)
        assertEquals("C", result.updatedCurrentItem)
    }

    @Test
    fun `removing item after currentIndex preserves currentIndex and current item`() {
        val list = listOf("A", "B", "C", "D")
        val result = RemoteQueueReducer.removeNonCurrentItem(
            list = list,
            currentIndex = 1, // "B"
            removeIndex = 3   // "D"
        )

        assertEquals(listOf("A", "B", "C"), result.updatedList)
        assertEquals(1, result.updatedIndex)
        assertEquals("B", result.updatedCurrentItem)
    }

    @Test
    fun `replaceItemAt updates target item without changing list length`() {
        val list = listOf("A", "B", "C")
        val updated = RemoteQueueReducer.replaceItemAt(list, replaceIndex = 1, newItem = "B_fav")

        assertEquals(listOf("A", "B_fav", "C"), updated)
    }
}
